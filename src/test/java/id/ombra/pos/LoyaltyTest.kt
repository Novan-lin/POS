package id.ombra.pos

import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test

class LoyaltyTest {
    private val member = Customer("Asep", "08123456789", member = true)
    private val latte = Item("Latte", "Coffee", 18000)
    private val policy = PointPolicy(spend = 6000, value = 500, minimum = 2, cap = 10)
    private val base = Store().put(latte).putClient(member).setPointPolicy(policy, true, "Owner")
    private fun sale(s: Store): Store {
        val cart = s.selectClient(member).add(latte)
        return cart.pay(cart.draft.id, "Cash", 18000)
    }

    @Test fun updatedRateDoesNotRepriceExistingSales() {
        val earned = sale(base)
        assertEquals(3L, earned.points(member.id))
        val cart = earned.selectClient(member).add(latte).redeem(true)
        assertEquals(3L, cart.draft.used)
        assertEquals(16500L, cart.draft.total)
        assertEquals(-1500L, cart.draft.breakdown().toMap()["Poin"])
        val paid = cart.pay(cart.draft.id, "Cash", 16500)
        val changed = paid.setPointPolicy(PointPolicy(), true, "Owner")
        val restored = storeJson.decodeFromString<Store>(storeJson.encodeToString(changed))
        restored.validate()
        assertEquals(16500L, restored.history.single { it.used > 0 }.total)
        assertEquals(2L, restored.points(member.id))
        assertEquals(16000L, restored.selectClient(member).add(latte).redeem(true).draft.total)
    }

    @Test fun capUsesNetOfDiscountAndOnlyWholePoints() {
        val cart = sale(sale(base)).selectClient(member).add(latte).applyDiscount(25, 0)
        val result = cart.redeem(true)
        assertEquals(2L, result.draft.used)
        assertEquals(12500L, result.draft.total)
        assertEquals(cart.draft.total, result.redeem(false).draft.total)
        assertThrows(IllegalArgumentException::class.java) { cart.applyDiscount(50,0).redeem(true) }
    }

    @Test fun blocksInsufficientPointsDisabledRedemptionAndStacking() {
        val s = sale(base)
        for (p in listOf(policy.copy(minimum = 4), policy.copy(cap = 0), policy.copy(combine = false))) {
            val cart = s.copy(rules = s.rules.copy(member = 5, points = p)).selectClient(member).add(latte)
            assertThrows(IllegalArgumentException::class.java) { cart.redeem(true) }
        }
    }

    @Test fun splitKeepsPointValueAndReservations() {
        val cart = sale(base).selectClient(member).add(latte).add(latte).redeem(true)
        val split = cart.splitDraft(cart.draft, mapOf(0 to 1), "Owner")
        assertEquals(34500L, split.open.sumOf { it.total })
        assertEquals(0L, split.availablePoints(member.id, ""))
        split.validate()
    }

    @Test fun ownerOnlyWithNoPendingOrderAndValidValues() {
        assertThrows(IllegalArgumentException::class.java) { base.setPointPolicy(policy, false, "Kasir") }
        val cart = base.selectClient(member).add(latte)
        for (s in listOf(cart,cart.saveBill()))
            assertThrows(IllegalArgumentException::class.java) { s.setPointPolicy(policy, true, "Owner") }
        for (p in listOf(policy.copy(spend = 0), policy.copy(value = 0), policy.copy(minimum = 0), policy.copy(cap = 101)))
            assertThrows(IllegalArgumentException::class.java) { base.setPointPolicy(p, true, "Owner") }
    }

    @Test fun encryptedBackupKeepsPolicyAndPendingRedemption() {
        val held = sale(base).selectClient(member).add(latte).redeem(true).saveBill()
        val recovered = restore(backup(held, "uji-poin"), "uji-poin").store
        assertEquals(policy, recovered.rules.points)
        assertEquals(16500L, recovered.open.single().total)
        assertEquals(0L, recovered.availablePoints(member.id, ""))
    }

    @Test fun oldFormatDefaultsToOriginalRates() {
        assertEquals(PointPolicy(), storeJson.decodeFromString<Rules>("{}").points)
        val old = storeJson.decodeFromString<Bill>("""{"used":3}""")
        assertEquals(-3000L, old.breakdown().toMap()["Poin"])
    }
}
