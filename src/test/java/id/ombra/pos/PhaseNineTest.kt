package id.ombra.pos

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PhaseNineTest {
    private val latte = Item("Latte", "Kopi", 20000, stock = 10)
    private val water = Item("Air", "Minum", 5000, stock = 10)
    private val member = Customer("Nia", "081234", true)
    private val base = Store().put(latte).put(water).putClient(member)
    private fun Store.cash() = pay(draft.id, "Cash", draft.total)
    private fun rejected(action: () -> Unit) =
        assertThrows(IllegalArgumentException::class.java) { action() }

    @Test fun removeLineRequiresRealPayment() {
        val cart = base.add(latte).add(water).applyDiscount(0, 20000).quantity(0, -1)
        assertEquals(0L, cart.draft.fixed)
        assertEquals(5000L, cart.draft.total)
        rejected { cart.pay(cart.draft.id, "Cash", 0) }
        assertEquals(10, cart.item(water.id).stock)
        assertEquals(9, cart.cash().item(water.id).stock)
        val legacy = cart.copy(draft = cart.draft.copy(fixed = 20000, customer = "Nia"))
        rejected { legacy.cash() }
        rejected { legacy.saveBill() }
    }

    @Test fun memberLimitSurvivesEitherOrder() {
        val cart = base.copy(rules = Rules(member = 5)).add(latte)
        val selected = cart.applyDiscount(0, 19500).selectClient(member)
        assertEquals(19000L, selected.draft.total)
        rejected { selected.applyDiscount(0, 19500) }
        assertEquals(1000L, selected.applyDiscount(0, 18000).cash().history.single().total)
    }

    @Test fun fullDiscountRequiresOwnerAndReason() {
        val owner = Staff("Ana", "Owner", "salt", pinHash("123456", "salt"))
        val free = base.add(latte).applyDiscount(100, 0)
        rejected { free.cash() }
        val cart = free.copy(staff = listOf(owner))
        fun pay(pin: String, reason: String) =
            cart.pay(cart.draft.id, "Cash", 0, "Adi", ownerPin = pin, freeReason = reason)
        rejected { pay("123456", " ") }
        rejected { pay("999999", "Promo") }
        val paid = pay("123456", "Promo")
        assertEquals("Adi", paid.logs.single().who)
        assertTrue(paid.logs.single().event.contains("Ana · Promo"))
        assertFalse(paid.logs.single().event.contains("123456"))
        assertEquals(0L, paid.history.single().total)
    }

    @Test fun disabledOpenBillCanStillBeCorrected() {
        val cart = base.chooseTable("01").add(latte).add(water).saveBill()
            .put(latte.copy(active = false)).chooseTable("01")
        rejected { cart.quantity(0, 1) }
        rejected { cart.saveBill() }
        rejected { cart.cash() }
        val paid = cart.quantity(0, -1).cash()
        assertEquals(10, paid.item(latte.id).stock)
        assertTrue(paid.open.isEmpty())
    }

    @Test fun datedGoodsAndNestedIngredients() {
        val today = LocalDate.now()
        val milk = Item("Susu", "Bahan", 1, stock = 500, unit = "ml", expiry = today.toString())
        val drink = latte.copy(stock = null, recipe = mapOf(milk.id to 100))
        val bundle = Item("Paket", "Paket", 25000, parts = mapOf(drink.id to 1, water.id to 1))
        val order = base.put(milk).put(drink).put(bundle).add(bundle)
        assertEquals(400, order.cash().item(milk.id).stock)
        val stale = order.put(milk.copy(expiry = today.minusDays(1).toString()))
        assertFalse(stale.available(bundle))
        rejected { stale.quantity(0, 1) }
        rejected { stale.cash() }
        rejected { stale.add(drink) }
        rejected { order.put(drink.copy(active = false)).cash() }
        rejected { order.put(drink.copy(recipe = mapOf(milk.id to 50))).cash() }
        val expired = water.copy(expiry = "2020-01-01")
        rejected { base.put(expired).add(expired) }
    }

    @Test fun spentOrReservedPointsCannotGoNegative() {
        val earned = base.selectClient(member).add(latte).cash()
        val first = earned.history.single()
        val cart = earned.selectClient(member).add(water).redeem(true)
        val reserved = cart.saveBill()
        rejected { reserved.refund(first.id, "Batal", emptySet()) }
        val spent = cart.cash()
        assertEquals(2L, spent.refundPointShortage(first))
        rejected { spent.refund(first.id, "Batal", emptySet()) }
        val reversed = spent.refund(cart.draft.id, "Batal", emptySet())
            .refund(first.id, "Batal", emptySet())
        assertEquals(0L, reversed.points(member.id))
    }

    @Test fun activeTicketKeepsItsCurrentDestination() {
        val sale = base.chooseTable("02").add(latte).cash()
        rejected { sale.finishTable("02") }
        val moved = sale.moveTable("02", "03")
        rejected { moved.finishTable("03") }
        assertEquals("03", moved.location(moved.history.single()).table)
        val reversed = moved.refund(moved.history.single().id, "Batal", emptySet())
        assertFalse(reversed.finishTable("03").inUse("03"))
    }

    @Test fun takeawayAndUntrackedOrdersStillAllowManualRelease() {
        val held = base.chooseTable("01").add(latte).saveBill()
        val sale = held.chooseTable("01").switchType(true).cash()
        assertTrue(sale.inUse("01"))
        assertFalse(sale.finishTable("01").inUse("01"))
        val off = base.rules.toggleFeature("Dapur", false).toggleFeature("Antrean", false)
        val paid = base.copy(rules = off).chooseTable("01").add(water).cash()
        assertFalse(paid.finishTable("01").inUse("01"))
    }

    @Test fun pointsCoverFullAmountAndDuplicateTapIsRejected() {
        val tea = Item("Teh", "Minum", 2000, stock = 3)
        val earned = base.put(tea).selectClient(member).add(latte).cash()
        val cart = earned.selectClient(member).add(tea).redeem(true)
        val paid = cart.cash()
        assertEquals(0L, paid.history.first().total)
        assertEquals(0L, paid.points(member.id))
        rejected { paid.pay(cart.draft.id, "Cash", 0) }
        assertEquals(2, paid.item(tea.id).stock)
    }

    @Test fun bulkPriceDropInvalidatesOldDiscount() {
        val bulk = latte.copy(bulkQty = 2, bulkPrice = 9000)
        val cart = base.put(bulk).add(bulk).applyDiscount(0, 19000).quantity(0, 1)
        assertEquals(18000L, cart.draft.total)
        val paid = cart.pay(cart.draft.id, "QRIS", 18000)
        assertEquals(18000L, paid.history.single().total)
        assertEquals(8, paid.item(bulk.id).stock)
    }
}
