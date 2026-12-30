package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class SplitBillTest {
    private val coffee = Item("Kopi", "Coffee", 10001, cost = 1000, stock = 10, taxRate = 10, bulkQty = 2, bulkPrice = 9001)
    private val fries = Item("Fries", "Makanan", 8003, cost = 2000, stock = 10, taxRate = 5)
    private val member = Customer("Uji", "0812345", member = true)
    private val start = Store(rules = Rules(dine = 7, member = 3)).put(coffee).put(fries).putClient(member)
    private val day = now().take(10)

    @Test fun splitPreservesWholeInvoiceAmountsAndStockExactly() {
        val cart = start.selectClient(member).chooseTable("01").add(coffee).add(coffee).add(fries).applyDiscount(0, 1001)
        val original = cart.draft
        val held = cart.splitDraft(original, mapOf(0 to 1), "Owner")
        val first = held.draft
        val second = held.open.single { it.id != first.id }
        assertEquals(original.id, first.id)
        assertEquals(original.total, first.total + second.total)
        assertEquals(original.tax, first.tax + second.tax)
        assertEquals(original.serviceFee, first.serviceFee + second.serviceFee)
        assertEquals(original.discount, first.discount + second.discount)
        assertEquals(9001L, first.lines.single().unitPrice)
        assertEquals(original.needs, (first.needs.keys + second.needs.keys).associateWith { (first.needs[it] ?: 0) + (second.needs[it] ?: 0) })
        assertEquals(2, held.reserved(coffee.id))
        assertEquals(1, held.reserved(fries.id))
        assertNotEquals(first.queue, second.queue)
        assertEquals(first.visit, second.visit)
        held.validate()
        assertThrows(IllegalArgumentException::class.java) { held.quantity(0, 1) }
        assertThrows(IllegalArgumentException::class.java) { held.applyDiscount(10, 0) }
        val paid = held.pay(first.id, "Cash", first.total)
        assertEquals(1, paid.open.size)
        assertEquals(9, paid.item(coffee.id).stock)
        val reopened = paid.chooseTable("01")
        assertEquals(second.id, reopened.draft.id)
        val full = reopened.pay(second.id, "QRIS", second.total)
        assertEquals(8, full.item(coffee.id).stock)
        assertEquals(9, full.item(fries.id).stock)
        assertEquals(original.total, report(full, day, day).getValue("Ringkasan")[4][1])
        assertEquals(first.total, report(full, day, day).getValue("Pembayaran")[0][1])
        assertEquals(second.total, report(full, day, day).getValue("Pembayaran")[1][1])
        assertEquals(full, restore(backup(full, "test12345"), "test12345").store)
    }

    @Test fun splitRejectsEmptyOrIndivisiblePoints() {
        val p = Item("A", "Lain", 500)
        val line = Line(p.id, p.name, p.price, listOf(Part(p.id, p.name, 1, null)), qty = 2)
        val bill = Bill(lines = listOf(line), used = 1)
        assertThrows(IllegalArgumentException::class.java) { bill.splitParts(mapOf(0 to 1)) }
        assertThrows(IllegalArgumentException::class.java) { bill.copy(used = 0).splitParts(emptyMap()) }
        assertThrows(IllegalArgumentException::class.java) { bill.copy(used = 0).splitParts(mapOf(0 to 2)) }
    }

    @Test fun mergeUnpaidVisitsKeepsBillsAndRejectsPaidSource() {
        val a = start.chooseTable("01").add(coffee).saveBill()
        val b = a.chooseTable("02").add(fries).saveBill()
        val original = b.open.associate { it.id to it.total }
        val merged = b.mergeTables("01", "02")
        assertFalse(merged.inUse("01"))
        assertTrue(merged.inUse("02"))
        assertEquals(original, merged.open.associate { it.id to it.total })
        assertTrue(merged.open.all { it.table == "02" && it.visit == merged.seated["02"] })
        merged.validate()
        val paidSource = start.chooseTable("01").add(coffee).let { it.pay(it.draft.id, "Cash", it.draft.total) }
        val two = paidSource.chooseTable("02").add(fries).saveBill()
        assertThrows(IllegalArgumentException::class.java) { two.mergeTables("01", "02") }
    }
}
