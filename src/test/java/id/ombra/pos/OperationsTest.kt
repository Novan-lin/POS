package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class OperationsTest {
    val day = now().take(10)
    val coffee = Item("Kopi", "Minum", 20000, 5000)
    val customer = Customer("Ayu", "081234", true)
    val store = Store().put(coffee).putClient(customer)
    val withShift = store.copy(rules = Rules(features = Rules().features + "Shift"))

    @Test
    fun priceAndTicket() {
        val item = coffee.copy(taxRate = 10, bulkQty = 2, bulkPrice = 18000)
        val cart =
            store
                .put(item)
                .copy(rules = Rules(dine = 5, member = 10))
                .selectClient(customer)
                .add(item)
                .add(item)
        val b = cart.draft
        assertEquals(36000L, b.subtotal)
        assertEquals(3600L, b.discount)
        assertEquals(3240L, b.tax)
        assertEquals(1620L, b.serviceFee)
        assertEquals(37260L, b.total)
        val saved = cart.saveBill()
        val sale = saved.copy(draft = saved.open.single()).pay(b.id, "Cash", 40000)
        val receipt = sale.history.single()
        assertEquals(1, receipt.queue)
        assertEquals(3L, sale.points(customer.id))
        assertFalse(receiptText(sale.shop, receipt, true).contains("Rp"))
        assertTrue(receiptText(sale.shop, receipt).contains("Rp37.260"))
        assertEquals(24020L, report(sale, day, day).getValue("Laba Rugi")[2][1])
        val next = sale.selectClient(customer).add(item)
        assertEquals(2, next.saveBill().open.first().queue)
    }

    @Test
    fun debtAndShifts() {
        val noShift = withShift.add(coffee)
        assertThrows(IllegalArgumentException::class.java) {
            noShift.pay(noShift.draft.id, "Cash", 20000)
        }
        val cart = withShift.startShift("A", 100000).selectClient(customer).add(coffee)
        val id = cart.draft.id
        val debt = cart.pay(id, "Kasbon", 5000, "A")
        assertEquals(15000L, debt.history.single().balance)
        assertEquals(105000L, debt.expected(debt.activeShift!!))
        assertEquals(0L, debt.points(customer.id))
        assertThrows(IllegalArgumentException::class.java) { debt.collect(id, 15001, "Cash", "A") }
        val second =
            debt
                .closeShift("A", 105000)
                .startShift("B", 20000)
                .collect(id, 5000, "Cash", "B")
                .collect(id, 10000, "QRIS", "B")
        assertEquals(2L, second.points(customer.id))
        assertEquals(25000L, second.expected(second.activeShift!!))
        val book = report(second, day, day)
        assertEquals(20000L, book.getValue("Ringkasan")[4][1])
        assertEquals(10000L, book.getValue("Pembayaran")[0][1])
        assertEquals(10000L, book.getValue("Pembayaran")[1][1])
        assertEquals(1, book.getValue("Piutang").size)
        val refund = second.refund(id, "Batal", emptySet())
        assertEquals(15000L, refund.expected(refund.activeShift!!))
        assertEquals(105000L, refund.expected(refund.shifts.last()))
        assertEquals(0L, refund.points(customer.id))
    }

    @Test
    fun recipe() {
        val milk = Item("Susu", "Bahan", 1, 15, 300, unit = "ml")
        val latte = coffee.copy(recipe = mapOf(milk.id to 150))
        val pack = Item("Duo", "Paket", 30000, parts = mapOf(latte.id to 2))
        val cart = store.put(milk).put(latte).put(pack).add(pack)
        assertThrows(IllegalArgumentException::class.java) { cart.add(latte) }
        val paid = cart.pay(cart.draft.id, "Cash", 30000)
        assertEquals(0, paid.item(milk.id).stock)
        assertEquals(4500L, report(paid, day, day).getValue("Laba Rugi")[1][1])
        assertEquals(300, paid.refund(cart.draft.id, "Uji", setOf(milk.id)).item(milk.id).stock)
        paid.validate()
    }

    @Test
    fun importAndLegacy() {
        val legacy =
            storeJson.decodeFromString<Store>(
                """{"version":1,"items":[{"name":"Susu","group":"Minum","price":5000}]}"""
            )
        legacy.validate()
        val rows = listOf(header(false), "Air;Minum;2000;1000;2;899")
        val added = legacy.importCsv(false, rows)
        assertEquals("899", added.items.last().barcode)
        assertThrows(IllegalArgumentException::class.java) { added.importCsv(false, rows) }
        assertThrows(IllegalArgumentException::class.java) {
            store.importCsv(true, listOf(header(true), "Dina;081234;1"))
        }
    }

    @Test
    fun pin() {
        val salt = uid()
        val staff = Staff("A", "Owner", salt, pinHash("123456", salt))
        assertTrue(staff.matches("123456"))
        assertFalse(staff.matches("999999"))
        val locked = withShift.copy(staff = listOf(staff))
        assertEquals(locked, restore(backup(locked, "abcdef12"), "abcdef12").store)
    }

    @Test
    fun delayedSettlement() {
        val sale = store.selectClient(customer).add(coffee)
        val b =
            sale
                .pay(sale.draft.id, "Kasbon", 0)
                .history
                .single()
                .copy(
                    paid = "2026-01-01 11:20",
                    collections = listOf(Settlement(20000, "Cash", "2026-01-02 09:20", "", "A")),
                )
        val paid = store.copy(history = listOf(b))
        val earlier = report(paid, "2026-01-01", "2026-01-01")
        val later = report(paid, "2026-01-02", "2026-01-02")
        assertEquals(0, earlier.getValue("Ringkasan")[1][1])
        assertEquals(20000L, earlier.getValue("Piutang").last().last())
        assertEquals(0L, earlier.getValue("Pembayaran")[0][1])
        assertEquals(20000L, later.getValue("Pembayaran")[0][1])
        assertEquals(0L, later.getValue("Ringkasan")[4][1])
    }

    @Test
    fun kitchenWithoutQueue() {
        val base =
            store
                .copy(rules = Rules(features = Rules().features - "Antrean"))
                .selectClient(customer)
                .add(coffee)
        val held = base.saveBill().open.single()
        assertTrue(held.tracked)
        assertEquals(0, held.queue)
    }

    @Test
    fun stockSharedByRecipes() {
        val raw = Item("Susu", "Bahan", 1, 12, 150, unit = "ml")
        val a = coffee.copy(recipe = mapOf(raw.id to 100))
        val b = a.copy(id = uid(), name = "Latte")
        val pair = Item("Dua", "Paket", 35000, parts = mapOf(a.id to 1, b.id to 1))
        val catalog = store.put(raw).put(a).put(b).put(pair)
        assertFalse(catalog.available(pair))
    }
}
