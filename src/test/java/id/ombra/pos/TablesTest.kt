package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class TablesTest {
    val coffee = Item("Aren", "Kopi", 20000, 6000, 20)
    val store = Store().put(coffee)
    val cart = store.chooseTable("01").add(coffee)
    val paid = cart.pay(cart.draft.id, "Cash", 20000)

    @Test
    fun memberRatesEndToEnd() {
        val member = Customer("Nia", "0812345", true)
        for (rate in (0..10) + listOf(99, 100)) {
            val rules = requireNotNull(store.rules.withPercentages("0", "0", rate.toString()))
            val order =
                store
                    .copy(rules = rules)
                    .putClient(member)
                    .selectClient(member)
                    .chooseTable("02")
                    .add(coffee)
            val expected = 20000L - 200 * rate
            assertEquals(expected, order.draft.total)
            val held = order.saveBill().chooseTable("02")
            val result = held.pay(held.draft.id, "Cash", 20000)
            val b = result.history.single()
            assertEquals(expected, b.total)
            assertTrue(receiptText(result.shop, b).contains(money(expected)))
            assertEquals(
                expected,
                report(result, b.paid.take(10), b.paid.take(10)).getValue("Ringkasan")[4][1],
            )
        }
    }

    @Test
    fun editingZeroDoesNotForceAnExtraDigit() {
        val rules = Rules(member = 10)
        assertNull(rules.withPercentages("0", "0", ""))
        assertNull(rules.withPercentages("0", "0", "101"))
        assertNull(rules.withPercentages("0", "0", "-1"))
        assertEquals(5, rules.withPercentages("1", "2", "5")!!.member)
        assertEquals(9, rules.withPercentages("1", "2", "09")!!.member)
    }

    @Test
    fun payThenAddAndManuallyFinish() {
        assertTrue(paid.inUse("01"))
        val next = paid.chooseTable("01").add(coffee)
        assertEquals(paid.history.single().visit, next.draft.visit)
        assertThrows(IllegalArgumentException::class.java) { next.finishTable("01") }
        val second = next.pay(next.draft.id, "QRIS", 20000)
        assertTrue(second.inUse("01"))
        var served = second
        for (order in second.history) repeat(3) {
            served = served.advanceKitchen(served.history.first { it.id == order.id })
        }
        val clear = served.finishTable("01")
        assertFalse(clear.inUse("01"))
        assertNotEquals(next.draft.visit, clear.chooseTable("01").draft.visit)
        assertEquals(18, clear.item(coffee.id).stock)
    }

    @Test
    fun heldBillFollowsMoveWithoutName() {
        val held = cart.saveBill()
        assertThrows(IllegalArgumentException::class.java) { held.finishTable("01") }
        val moved = held.moveTable("01", "02")
        assertFalse(moved.inUse("01"))
        val reopened = moved.chooseTable("02")
        assertEquals(cart.draft.id, reopened.draft.id)
        val again = reopened.add(coffee).saveBill()
        assertEquals(40000L, again.open.single().total)
        assertEquals(2, again.reserved(coffee.id))
        again.validate()
        assertEquals(again, restore(backup(again, "test-1234"), "test-1234").store)
    }

    @Test
    fun paidMoveRetainsInvoiceAndUpdatesKitchen() {
        val moved = paid.moveTable("01", "03")
        val b = moved.history.single()
        assertTrue(receiptText(moved.shop, b).contains("Meja 01"))
        val printed = receiptText(moved.shop, moved.location(b), true)
        assertTrue(printed.contains("Meja 03"))
        assertFalse(printed.contains("Rp"))
        assertEquals("Diproses", moved.advanceKitchen(b).history.single().stage)
        assertTrue(moved.refund(b.id, "Batal", setOf(coffee.id)).inUse("03"))
    }

    @Test
    fun cannotOverwriteAnotherVisit() {
        val both = paid.chooseTable("02").add(coffee).saveBill()
        assertThrows(IllegalArgumentException::class.java) { both.moveTable("01", "02") }
        assertThrows(IllegalArgumentException::class.java) { both.add(coffee).chooseTable("02") }
        assertEquals(2, both.seated.size)
    }

    @Test
    fun outletAndOwnerBoundaries() {
        val custom = paid.configureTable(null, "Teras", true)
        assertThrows(IllegalArgumentException::class.java) {
            custom.configureTable("01", null, true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            custom.configureTable("02", "teras", true)
        }
        assertThrows(IllegalArgumentException::class.java) {
            custom.configureTable("02", null, false)
        }
        val staff = Staff("Ana", "Owner", "salt", pinHash("123456", "salt"))
        val full = custom.copy(staff = listOf(staff)).createOutlet("Barat", "Ana")
        val other = full.switchOutlet(full.inactiveOutlets.single().outletId, "Ana")
        assertFalse(other.inUse("01"))
        assertFalse("Teras" in other.tables)
        assertTrue(other.switchOutlet(full.outletId, "Ana").inUse("01"))
    }

    @Test
    fun takeawayClearsDraftTableAndLegacyDataLoads() {
        val legacy = storeJson.decodeFromString<Store>("""{"version":1}""")
        assertEquals(12, legacy.tables.size)
        assertTrue(legacy.seated.isEmpty())
        val order = cart.switchType(true)
        assertFalse(order.inUse("01"))
        val sale = order.pay(order.draft.id, "Cash", 20000)
        assertFalse(receiptText(sale.shop, sale.history.single()).contains("Meja"))
        sale.validate()
    }
}
