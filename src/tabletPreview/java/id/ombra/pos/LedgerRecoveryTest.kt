package id.ombra.pos

import android.content.Context
import androidx.room.Room
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

internal inline fun <T> Ledger.useLedger(action: (Ledger) -> T): T = try { action(this) } finally { close() }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LedgerRecoveryTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private fun database(name: String) = Room.databaseBuilder(context, Ledger::class.java, name)
        .allowMainThreadQueries().build()

    @Test fun legacySectionsUpgradeAndTransactionalFailurePreserveData() {
        val name = "legacy-test-${uid()}.db"
        val p = Item("Kopi", "Kopi", 20000, cost = 5000, stock = 20)
        val old = Store().put(p).add(p).let { it.pay(it.draft.id, "Cash", 20000) }
        val held = old.add(p).let { it.copy(draft = it.draft.copy(customer = "Uji")).saveBill() }
        try {
            database(name).useLedger { ledger ->
                // Old section layout before the wallet/outlet sections. SQLite schema is still version 1.
                val sections = mapOf(
                    "current" to storeJson.encodeToString(JsonObject(
                        storeJson.encodeToJsonElement(Store.serializer(), held.copy(history = emptyList(), changes = emptyList(), expenses = emptyList())).jsonObject
                            .filterKeys { it !in setOf("wallet", "inactiveOutlets", "outletId", "outletLabel", "tables", "seated") }
                    )),
                    "history" to storeJson.encodeToString(held.history),
                    "changes" to storeJson.encodeToString(held.changes),
                    "expenses" to storeJson.encodeToString(held.expenses),
                )
                ledger.runInTransaction {
                    sections.forEach { (key, value) -> ledger.pages().put(Page(key, 0, value.toByteArray())) }
                }
                val loaded = ledger.read()
                assertEquals(held, loaded)
                val next = loaded.copy(draft = loaded.open.single())
                ledger.save(loaded, next)
                assertTrue(ledger.pages().sectionCount("wallet") > 0)
                assertTrue(ledger.pages().sectionCount("outlets") > 0)
                assertThrows(IllegalStateException::class.java) {
                    ledger.runInTransaction {
                        ledger.pages().put(Page("current", 0, "rusak".toByteArray()))
                        error("Simulasi kegagalan sebelum transaksi selesai")
                    }
                }
                assertEquals(next, ledger.read())
            }
            database(name).useLedger { ledger ->
                val active = ledger.read()
                assertEquals(held.history, active.history)
                assertEquals(held.open, active.open)
                val encrypted = backup(active, "cadangan123")
                assertThrows(Exception::class.java) { restore(encrypted, "salah123") }
                assertEquals(active, ledger.read())
                val corrupt = encrypted.copyOf().apply { this[lastIndex] = (last().toInt() xor 1).toByte() }
                assertThrows(Exception::class.java) { restore(corrupt, "cadangan123") }
                assertEquals(active, ledger.read())
                val restored = restore(encrypted, "cadangan123").store
                ledger.save(active, restored)
                assertEquals(active, ledger.read())
                val recovery = File(context.filesDir, "test-recovery-${uid()}.ombra")
                try {
                    writeRecovery(recovery, encrypted)
                    assertArrayEquals(encrypted, recovery.readBytes())
                    assertEquals(active, restore(recovery.readBytes(), "cadangan123").store)
                } finally { recovery.delete() }
            }
        } finally { context.deleteDatabase(name) }
    }
    @Test fun importIntoNewInstallationVerifiesEveryOutletAfterReopen() {
        val name = "restore-new-${uid()}.db"
        val owner = Staff("Owner", "Owner", "owner-salt", ByteArray(32))
        val customer = Customer("Asep", "08123456789", true)
        val coffee = Item("Latte", "Coffee", 18000, stock = 7)
        val source = Store(staff = listOf(owner)).put(coffee).putClient(customer)
            .selectClient(customer).add(coffee)
        val sale = source.pay(source.draft.id, "Cash", 18000)
        val held = sale.selectClient(customer).add(coffee).saveBill()
        val full = held.createOutlet("Kedua", "Owner")
        val other = full.switchOutlet(full.inactiveOutlets.single().outletId, "Owner")
        val bytes = backup(other, "file-password")
        val imported = restore(bytes.inputStream().readBackup(), "file-password").store
        try {
            database(name).useLedger { db ->
                val fresh = db.read()
                val installed = fresh.setupOwner("Perangkat baru", owner)
                db.save(fresh, installed)
                db.save(installed, imported, verify = true)
            }
            database(name).useLedger { db ->
                val reopened = db.read()
                assertEquals(other, reopened)
                val original = reopened.switchOutlet(full.outletId, "Owner")
                assertEquals(6, original.item(coffee.id).stock)
                assertEquals(held.history, original.history)
                assertEquals(held.open, original.open)
                assertEquals(held.customers, original.customers)
                // Simulate a missed section write. Verification must roll back even the current page.
                val stale = reopened.copy(inactiveOutlets = emptyList())
                assertThrows(IllegalStateException::class.java) {
                    db.save(stale, stale.copy(outletLabel = "Tidak boleh tersimpan"), verify = true)
                }
                assertEquals(reopened, db.read())
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun sqlitePageLimitFailureRollsBackWholeSave() {
        val name = "full-test-${uid()}.db"
        val p = Item("Kopi", "Kopi", 20000, cost = 5000)
        val active = Store().put(p).add(p).let { it.pay(it.draft.id, "Cash", 20000) }
        try {
            Room.databaseBuilder(context, Ledger::class.java, name)
                .setJournalMode(androidx.room.RoomDatabase.JournalMode.TRUNCATE)
                .allowMainThreadQueries().build().useLedger { ledger ->
                ledger.save(Store(), active)
                val bill = active.history.single()
                val huge = active.copy(history = List(1000) { n -> bill.copy(id = "full-test-$n", note = "X".repeat(120)) } + active.history)
                // PRAGMA max_page_count is connection-local. Pin the writer via a
                // transaction and use a single non-WAL connection for this fault injection.
                var writeFailure: Throwable? = null
                val failure = assertThrows(Exception::class.java) {
                    ledger.runInTransaction {
                        val sql = ledger.openHelper.writableDatabase
                        val pages = sql.query("PRAGMA page_count").use { c -> check(c.moveToFirst()); c.getInt(0) }
                        val limit = sql.query("PRAGMA max_page_count=$pages").use { c -> check(c.moveToFirst()); c.getInt(0) }
                        assertEquals(pages, limit)
                        try { ledger.save(active, huge) } catch (e: Exception) {
                            writeFailure = e
                            throw e
                        }
                    }
                }
                // SQLite can roll back the outer transaction itself when full; the final
                // Room rollback may throw a second exception. Inspect the write failure first.
                assertTrue("Expected SQLite storage-limit failure: write=$writeFailure outer=$failure", generateSequence(writeFailure ?: failure) { it.cause }.any {
                    it is android.database.sqlite.SQLiteFullException || it.message.orEmpty().contains("database or disk is full", true) ||
                        it.message.orEmpty().contains("SQLITE_FULL", true)
                })
                assertEquals(active, ledger.read())
            }
        } finally { context.deleteDatabase(name) }
    }

}
