package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class ProductionCapacityTest {
    private val milk = Item("Susu", "Bahan baku", 1, cost = 15, stock = 1000, unit = "ml")
    private val coffee = Item("Latte", "Coffee", 20000, recipe = mapOf(milk.id to 150))
    private val tea = Item("Milk tea", "Minum", 18000, recipe = mapOf(milk.id to 100))
    private val duo = Item("Duo", "Paket", 35000, parts = mapOf(coffee.id to 1, tea.id to 1))
    private val base = Store().put(milk).put(coffee).put(tea).put(duo)

    @Test fun sharedIngredientsAndReservations() {
        assertEquals(4L, base.productionCapacity(duo))
        assertEquals(3750L, base.estimatedCost(duo))
        val held = base.add(duo).let { it.copy(draft = it.draft.copy(customer = "Uji")).saveBill() }
        assertEquals(3L, held.productionCapacity(duo))
        val cart = held.add(coffee)
        assertEquals(2L, cart.productionCapacity(duo))
        assertEquals(4L, cart.productionCapacity(coffee))
        val resumed = held.copy(draft = held.open.single())
        assertEquals(3L, resumed.productionCapacity(duo)) // held bill is counted once
        val paid = cart.pay(cart.draft.id, "Cash", 20000)
        assertEquals(850, paid.item(milk.id).stock)
        assertEquals(2L, paid.productionCapacity(duo))
        val refunded = paid.refund(paid.history.single().id, "Uji", setOf(milk.id))
        assertEquals(3L, refunded.productionCapacity(duo))
    }

    @Test fun unlimitedUnavailableAndMissingCost() {
        val water = Item("Air", "Minum", 5000)
        val added = base.put(water)
        assertNull(added.productionCapacity(water))
        assertNull(added.estimatedCost(water))
        val depleted = added.put(milk.copy(stock = 50))
        assertEquals(0L, depleted.productionCapacity(coffee))
        assertFalse(depleted.available(coffee))
        val inactive = base.put(milk.copy(active = false))
        assertEquals(0L, inactive.productionCapacity(duo))
        assertEquals(3750L, base.estimatedCost(duo))
        assertEquals(2500L, base.put(milk.copy(cost = 10)).estimatedCost(duo))
        val sale = base.add(duo).let { it.pay(it.draft.id, "Cash", 35000) }
        val edited = sale.put(sale.item(milk.id).copy(cost = 10))
        assertEquals(15L, edited.history.single().lines.single().parts.first().cost)
    }
}
