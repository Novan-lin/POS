package id.ombra.pos

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString

// Keep each SQLite cursor row below Android's CursorWindow limit.
@Entity(primaryKeys = ["section", "position"])
data class Page(val section: String, val position: Int, val bytes: ByteArray)

@Dao
interface Pages {
    @Query("SELECT COUNT(*) FROM Page") fun count(): Int

    @Query("SELECT * FROM Page ORDER BY section, position") fun all(): List<Page>

    @Query("SELECT COUNT(*) FROM Page WHERE section = :section")
    fun sectionCount(section: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE) fun put(page: Page)

    @Query("DELETE FROM Page WHERE section = :section AND position >= :size")
    fun trim(section: String, size: Int)
}

@Database(entities = [Page::class], version = 1, exportSchema = false)
abstract class Ledger : RoomDatabase() {
    abstract fun pages(): Pages

    fun read(): Store {
        val sections = pages().all().groupBy { it.section }
        if (sections.isEmpty()) return Store(rules = Rules(features = Rules().features + "Shift"))
        fun readSection(name: String): String {
            val data = java.io.ByteArrayOutputStream()
            sections.getValue(name).forEachIndexed { index, row ->
                check(row.position == index)
                data.write(row.bytes)
            }
            return data.toString("UTF-8")
        }
        return decodeSections(sections.keys, ::readSection)
    }

    fun save(previous: Store, store: Store, verify: Boolean = false) {
        // Cart taps should not rewrite years of completed sales.
        runInTransaction {
            val initial = pages().count() == 0
            write("current", store.encodeCurrentSection())
            if (initial || previous.history !== store.history)
                write("history", storeJson.encodeToString(store.history))
            if (initial || previous.changes !== store.changes)
                write("changes", storeJson.encodeToString(store.changes))
            if (initial || previous.expenses !== store.expenses)
                write("expenses", storeJson.encodeToString(store.expenses))
            if (
                initial ||
                    previous.inactiveOutlets !== store.inactiveOutlets ||
                    pages().sectionCount("outlets") == 0
            )
                write("outlets", storeJson.encodeToString(store.inactiveOutlets))
            if (initial || previous.wallet !== store.wallet || pages().sectionCount("wallet") == 0)
                write("wallet", storeJson.encodeToString(store.wallet))
            // Throw before commit so Room rolls back every section on mismatch.
            if (verify) check(read() == store) { "Data hasil pemulihan tidak sesuai" }
        }
    }

    private fun write(name: String, text: String) {
        val bytes = text.toByteArray()
        val chunk = 256 * 1024
        var index = 0
        for (start in bytes.indices step chunk) {
            pages()
                .put(
                    Page(name, index++, bytes.copyOfRange(start, minOf(start + chunk, bytes.size)))
                )
        }
        pages().trim(name, index)
    }

    companion object {
        private var instance: Ledger? = null

        @Synchronized
        fun get(context: Context) =
            instance
                ?: Room.databaseBuilder(context.applicationContext, Ledger::class.java, "ombra.db")
                    .build()
                    .also { instance = it }
    }
}

class Register(app: Application) : AndroidViewModel(app) {
    private val ledger = Ledger.get(app)
    private val mutex = Mutex()
    var data by mutableStateOf<Store?>(null)
        private set

    var user by mutableStateOf("")
        private set
    var session by mutableLongStateOf(0L)
        private set
    val actor
        get() = user.ifEmpty { "Owner" }

    val owner
        get() =
            data?.staff?.let {
                it.isEmpty() || it.any { u -> u.enabled && u.name == user && u.role == "Owner" }
            } == true

    val manager
        get() =
            owner ||
                data?.staff?.any { it.enabled && it.name == user && it.role == "Supervisor" } ==
                    true

    fun login(name: String) {
        require(data?.staff?.any { it.name == name && it.enabled } == true) { "Pegawai tidak aktif" }
        session++
        user = name
        receipt = null
    }

    fun logout() {
        session++
        user = ""
        receipt = null
    }

    var message by mutableStateOf("")
    var loading by mutableStateOf(false)
        private set
    var loadFailed by mutableStateOf(false)
        private set
    var receipt by mutableStateOf<Bill?>(null)

    init {
        load()
    }

    fun load() {
        if (loading) return
        loading = true
        loadFailed = false
        task {
            try {
                data = withContext(Dispatchers.IO) { ledger.read() }
            } catch (e: Exception) {
                loadFailed = true
                throw e
            } finally { loading = false }
        }
    }

    fun task(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message =
                    if (e is IllegalArgumentException && e.message?.startsWith("Failed") == false)
                        e.message.orEmpty()
                    else "Proses gagal. Periksa penyimpanan, izin atau koneksi perangkat."
            }
        }
    }

    var paying by mutableStateOf(false)
        private set

    suspend fun restoreSnapshot(expected: Store, incoming: Store, password: String, expectedSession: Long) {
        mutex.withLock {
            require(owner && session == expectedSession && data == expected)
            require(expected.restoreBlock(incoming) == null)
            withContext(Dispatchers.IO) {
                val file = java.io.File(getApplication<Application>().filesDir, "recovery.ombra")
                // An empty destination must not overwrite the only pre-restore recovery copy.
                if (expected.hasBusinessData() || !file.exists())
                    writeRecovery(file, backup(expected, password))
            }
            require(owner && session == expectedSession && data == expected)
            withContext(Dispatchers.IO) { ledger.save(expected, incoming, verify = true) }
            data = incoming
            logout()
            message = "Data dipulihkan. ${incoming.backupSummary()}" +
                if (incoming.inactiveOutlets.isEmpty()) "" else " Periksa outlet lain di Pengaturan → Outlet dan meja."
        }
    }

    fun submitPayment(done: () -> Unit, change: (Store) -> Store) {
        if (paying) return
        paying = true
        persist(done, change, true, session)
    }

    fun edit(done: () -> Unit = {}, expectedSession: Long = session, change: (Store) -> Store) =
        persist(done, change, false, expectedSession)

    private fun persist(
        done: () -> Unit,
        change: (Store) -> Store,
        payment: Boolean,
        expectedSession: Long,
    ) {
        val outlet = data?.outletId
        task {
            try {
                mutex.withLock {
                    require(session == expectedSession) { "Sesi pegawai berubah. Ulangi tindakan." }
                    val previous = requireNotNull(data)
                    require(previous.outletId == outlet) { "Outlet berubah, buka ulang halaman" }
                    val next = change(previous)
                    withContext(Dispatchers.IO) { ledger.save(previous, next) }
                    data = next
                    // A transaction already saving may finish after logout. Keep it durable, but
                    // never show the former session's receipt/dialog or invoke a stale callback.
                    if (session != expectedSession) return@withLock
                    if (
                        previous.draft.id == next.draft.id &&
                            next.draft.lines.isNotEmpty() &&
                            previous.draft.fixed > next.draft.fixedLimit &&
                            next.draft.fixed == 0L
                    ) {
                        message =
                            "Diskon nominal dihapus karena melebihi sisa belanja. Periksa kembali total."
                    }
                    done()
                }
            } finally {
                if (payment) paying = false
            }
        }
    }
}
