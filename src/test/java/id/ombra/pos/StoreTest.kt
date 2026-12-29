package id.ombra.pos

import java.io.File
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class StoreTest {
    val coffee = Item("Kopi Susu Aren", "Coffee", 20000, 7000)
    val fries = Item("French Fries", "Makanan", 18000, 7000, 3)
    val pack = Item("Paket Santai", "Paket", 32000, parts = mapOf(coffee.id to 1, fries.id to 1))
    val start = Store().put(coffee).put(fries).put(pack)
    val day = LocalDate.now().toString()

    @Test
    fun cash() {
        val cart = start.add(coffee).add(coffee).add(fries)
        val id = cart.draft.id
        assertEquals(58000L, cart.draft.total)
        assertEquals(listOf(60000L, 100000L), suggestions(cart.draft.total))
        assertThrows(IllegalArgumentException::class.java) { cart.pay(id, "Cash", 50000) }
        val sale = cart.pay(id, "Cash", 100000)
        assertEquals(42000L, sale.history.single().let { it.received - it.total })
        assertThrows(IllegalArgumentException::class.java) { sale.pay(id, "Cash", 100000) }
        assertEquals(2, sale.item(fries.id).stock)
        assertTrue(receiptText(sale.shop, sale.history.first()).contains("Rp42.000"))
    }

    @Test
    fun suggestionsAlwaysLarger() {
        for (n in 1L..300000L step 103) {
            val (first, second) = suggestions(n)
            assertTrue(n < first && first < second)
        }
    }

    @Test
    fun reservations() {
        val s = start.add(pack).add(pack)
        val held = s.copy(draft = s.draft.copy(customer = "Andi")).saveBill()
        assertThrows(IllegalArgumentException::class.java) { held.add(fries).add(fries) }
        val next = held.cancel(s.draft.id, "Batal").add(pack).add(pack)
        val paid = next.pay(next.draft.id, "QRIS", 64000)
        assertEquals(1, paid.item(fries.id).stock)
        val refund = paid.refund(next.draft.id, "Salah input", setOf(fries.id))
        assertEquals(3, refund.item(fries.id).stock)
        assertThrows(IllegalArgumentException::class.java) {
            refund.refund(next.draft.id, "Lagi", emptySet())
        }
    }

    @Test
    fun sameNameDifferentBills() {
        var s = start
        repeat(2) {
            s =
                s.copy(draft = Bill(customer = "Andi", opened = "2025-05-01 23:55"))
                    .add(coffee)
                    .saveBill()
        }
        val bill = s.open.last()
        val sale = s.copy(draft = bill).add(fries).pay(bill.id, "QRIS", 38000)
        assertEquals(1, sale.open.size)
        assertNotEquals(bill.id, sale.open.first().id)
        assertEquals(38000L, report(sale, day, day).getValue("Ringkasan")[4][1])
    }

    @Test
    fun reportsAndWorkbook() {
        val cart = start.add(coffee).add(coffee).add(fries)
        val second = cart.pay(cart.draft.id, "Cash", 100000).add(pack)
        val sale = second.pay(second.draft.id, "QRIS", 32000)
        val s =
            sale.copy(
                expenses = listOf(Expense("Air & Listrik", "Umum", 10000, "Kas", day, false, ""))
            )
        val book = report(s, day, day)
        assertEquals(90000L, book.getValue("Ringkasan")[4][1])
        assertEquals(35000L, book.getValue("Laba Rugi")[1][1])
        assertEquals(45000L, book.getValue("Laba Rugi")[2][1])
        val file = File("build/test-exports/summary.xlsx")
        requireNotNull(file.parentFile).mkdirs()
        excel(book, file.outputStream())
        assertTrue(file.length() > 0)
    }

    @Test
    fun portableBackup() {
        val s = start.add(pack)
        val data = backup(s, "test-1234")
        assertEquals(s, restore(data, "test-1234").store)
        assertThrows(Exception::class.java) { restore(data, "test-4321") }
        data[data.lastIndex] = (data.last().toInt() xor 1).toByte()
        assertThrows(Exception::class.java) { restore(data, "test-1234") }
    }

    @Test
    fun reportOrdersRefundsByEventTimeAndExcludesUnpaidBills() {
        val earlier =
            start
                .add(coffee)
                .draft
                .copy(paid = "2026-12-28 22:10", method = "Cash", reversed = "2026-12-29 23:41")
        val later = start.add(fries).draft.copy(paid = "2026-12-29 23:37", method = "QRIS")
        val store =
            start.copy(history = listOf(later, earlier), open = listOf(start.add(pack).draft))
        val book = report(store, "2026-12-29", "2026-12-29")
        val entries = book.getValue("Transaksi")
        assertEquals(3, entries.size)
        assertEquals("2026-12-29 23:41", entries[1][0])
        assertEquals(-20000L, entries[1].last())
        assertEquals(-2000L, book.getValue("Ringkasan")[4][1])
        assertEquals(32000L, book.getValue("Ringkasan").last()[1])
        assertEquals(1, report(store, "2026-12-30", "2026-12-30").getValue("Transaksi").size)
    }
}
