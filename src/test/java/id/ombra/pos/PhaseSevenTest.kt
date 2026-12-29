package id.ombra.pos

import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class PhaseSevenTest {
    private val user = Customer("Dina", "08123456789")
    private val latte = Item("Latte", "Coffee", 20000, 4000, 12)
    private val base = Store(rules = Rules(member = 10)).put(latte)
    private val member = user.copy(member = true)
    private val store = base.saveCustomer(member, false, "Ani", true)

    private fun paid(): Store {
        val cart = store.add(latte).add(latte)
        return cart.pay(cart.draft.id, "Cash", 40000, "Ani")
    }

    @Test
    fun cashierCreatesMemberAndEarnsAfterPayment() {
        assertEquals(user.id, store.draft.client)
        assertEquals(10, store.draft.loyalty)
        assertEquals(0L, store.points(user.id))
        val paid = paid()
        assertEquals(36000L, paid.history.single().total)
        assertEquals(3L, paid.points(user.id))
        assertEquals("Ani", paid.logs.single().who)
        assertEquals(paid, storeJson.decodeFromString<Store>(storeJson.encodeToString(paid)))
    }

    @Test
    fun cashierCanEnrollExistingOnly() {
        val regular = base.saveCustomer(user, false, "Ani", true).add(latte)
        val saved = regular.saveCustomer(member, false, "Ani")
        assertEquals(1, saved.customers.size)
        assertEquals(18000L, saved.draft.total)
        assertThrows(IllegalArgumentException::class.java) {
            saved.saveCustomer(user, false, "Ani")
        }
        assertThrows(IllegalArgumentException::class.java) {
            regular.saveCustomer(member.copy(name = "X"), false, "Ani")
        }
        assertEquals(20000L, saved.saveCustomer(user, true, "Boss").draft.total)
    }

    @Test
    fun normalizedPhoneAndImport() {
        val q = "+62 812-3456-789"
        assertEquals(q, customerSeed(q).phone)
        assertEquals("Dina", customerSeed("Dina").name)
        assertTrue(user.matchesQuery(q))
        assertTrue(user.matchesQuery("dIn"))
        assertEquals(user.phone, phoneKey(q))
        assertThrows(IllegalArgumentException::class.java) { store.putClient(Customer("Lain", q)) }
        assertThrows(IllegalArgumentException::class.java) {
            store.importCsv(true, listOf(header(true), "Lain;$q;1"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            store.putClient(Customer("Lain", "123abc"))
        }
    }

    @Test
    fun changesApplyOnlyToPendingOrders() {
        val sale = paid()
        val saved = sale.selectClient(member).add(latte).redeem(true).saveBill()
        val current =
            saved
                .copy(draft = saved.open.single())
                .saveCustomer(user.copy(name = "Dini"), true, "Boss")
        assertEquals(20000L, current.draft.total)
        assertEquals(current.draft, current.open.single())
        assertEquals(0L, current.open.single().used)
        assertEquals("Dini", current.draft.customer)
        assertEquals("Dina", current.history.single().customer)
        assertEquals(36000L, current.history.single().total)
    }

    @Test
    fun openBillReservesPointsUntilCancelled() {
        val saved = paid().selectClient(member).add(latte).redeem(true).saveBill()
        val id = saved.open.single().id
        assertEquals(0L, saved.availablePoints(user.id, ""))
        assertEquals(3L, saved.availablePoints(user.id, id))
        val another = saved.selectClient(member).add(latte)
        assertThrows(IllegalArgumentException::class.java) { another.redeem(true) }
        assertEquals(15000L, another.cancel(id, "batal").redeem(true).draft.total)
    }

    @Test
    fun partialDebtRefundAndQrDisabled() {
        val cart = store.add(latte)
        val sale = cart.pay(cart.draft.id, "Kasbon", 3000)
        val id = cart.draft.id
        val disabled = sale.copy(rules = sale.rules.toggleFeature("QRIS", false))
        assertThrows(IllegalArgumentException::class.java) {
            disabled.collect(id, 1000, "QRIS", "Ani")
        }
        val partial = sale.collect(id, 5000, "QRIS", "Ani")
        assertEquals(10000L, partial.history.single().balance)
        assertEquals(0L, partial.points(user.id))
        val cancelled = partial.refund(id, "batal", setOf(latte.id))
        assertEquals(12, cancelled.item(latte.id).stock)
        assertEquals(0L, cancelled.history.single().balance)
        val day = now().take(10)
        assertTrue(report(cancelled, day, day).getValue("Pembayaran").all { it.last() == 0L })
    }

    @Test
    fun changedKitchenOrderReturnsToQueue() {
        val saved = store.add(latte).saveBill()
        val ready = saved.open.single().copy(stage = "Selesai")
        val editing = saved.copy(open = listOf(ready), draft = ready)
        val result = editing.add(latte).saveBill().open.single()
        assertEquals("Baru", result.stage)
        assertEquals(ready.queue, result.queue)
        assertEquals("Selesai", editing.pay(ready.id, "Cash", 20000).history.single().stage)
    }

    @Test
    fun disabledFeaturesCannotEnroll() {
        val rules = base.rules.toggleFeature("Pelanggan", false)
        assertFalse("Membership" in rules.features || "Kasbon" in rules.features)
        assertTrue("Pelanggan" in rules.toggleFeature("Membership", true).features)
        assertThrows(IllegalArgumentException::class.java) {
            base.copy(rules = rules).saveCustomer(member, false, "Ani")
        }
    }

    @Test
    fun emptyCartDropsStaleDiscount() {
        val s = base.add(latte)
        val discounted = s.copy(draft = s.draft.copy(fixed = 10000))
        assertEquals(20000L, discounted.quantity(0, -1).add(latte).draft.total)
    }
}
