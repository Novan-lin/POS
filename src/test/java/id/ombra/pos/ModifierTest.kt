package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class ModifierTest {
    private val milk = Item("Susu", "Bahan baku", 1, cost = 10, stock = 1000, unit = "ml")
    private val topping = Item("Jeli", "Bahan baku", 1, cost = 20, stock = 100, unit = "g")
    private val hot = ModifierChoice("Panas")
    private val ice = ModifierChoice("Es")
    private val large = ModifierChoice("Besar", 4000, ingredient = milk.id, quantity = 50)
    private val jelly = ModifierChoice("Jeli", 3000, ingredient = topping.id, quantity = 10)
    private val latte = Item("Latte", "Coffee", 20000, recipe = mapOf(milk.id to 150),
        taxRate = 10, bulkQty = 2, bulkPrice = 18000,
        modifierGroups = listOf(
            ModifierGroup("Suhu", listOf(hot, ice), required = true),
            ModifierGroup("Ukuran", listOf(large)),
            ModifierGroup("Topping", listOf(jelly), multiple = true)
        ))
    private val base = Store().put(milk).put(topping).put(latte)
    private val day = now().take(10)

    @Test fun priceRecipeWholesaleReceiptAndHistoricalSnapshots() {
        val cart = base.add(latte, setOf(hot.id, large.id, jelly.id), "sedikit es")
            .add(latte, setOf(ice.id))
        assertEquals(2, cart.draft.lines.size)
        assertEquals(43000L, cart.draft.subtotal)
        assertEquals(47300L, cart.draft.total)
        assertEquals(350, cart.draft.needs[milk.id])
        assertEquals(10, cart.draft.needs[topping.id])
        val paid = cart.pay(cart.draft.id, "Cash", 50000)
        assertEquals(650, paid.item(milk.id).stock)
        assertEquals(90, paid.item(topping.id).stock)
        assertEquals(3700L, report(paid, day, day).getValue("Laba Rugi")[1][1])
        assertTrue(receiptText(paid.shop, paid.history.single(), true).contains("Suhu: Panas"))
        assertTrue(receiptText(paid.shop, paid.history.single()).contains("Topping: Jeli"))
        val edited = paid.put(paid.item(milk.id).copy(cost = 100))
        assertEquals(3700L, report(edited, day, day).getValue("Laba Rugi")[1][1])
        val recovered = restore(backup(edited, "test12345"), "test12345").store
        assertEquals(edited, recovered)
        val refunded = recovered.refund(paid.history.single().id, "Uji", setOf(milk.id, topping.id))
        assertEquals(1000, refunded.item(milk.id).stock)
        assertEquals(100, refunded.item(topping.id).stock)
        assertEquals(0L, report(refunded, day, day).getValue("Laba Rugi")[1][1])
    }

    @Test fun requiredChoicesAndReservationsWithEditing() {
        assertThrows(IllegalArgumentException::class.java) { base.add(latte) }
        assertThrows(IllegalArgumentException::class.java) { base.add(latte, setOf(hot.id, ice.id)) }
        val low = base.put(topping.copy(stock = 5))
        assertThrows(IllegalArgumentException::class.java) { low.add(latte, setOf(hot.id, jelly.id)) }
        val original = base.add(latte, setOf(ice.id))
        val adjusted = original.configureLine(original.draft, 0, setOf(ice.id, large.id), "kurang gula")
        assertEquals(24000L, adjusted.draft.subtotal)
        assertEquals(200, adjusted.draft.needs[milk.id])
        val held = adjusted.copy(draft = adjusted.draft.copy(customer = "Uji")).saveBill()
        assertEquals(200, held.reserved(milk.id))
        assertThrows(IllegalArgumentException::class.java) { held.put(milk.copy(stock = 199)) }
        assertThrows(IllegalArgumentException::class.java) {
            adjusted.configureLine(original.draft, 0, setOf(ice.id), "stale")
        }
    }

    @Test fun catalogRoundTripAndUnknownExtraCost() {
        val rows = listOf(catalogHeader) + base.items.reversed().map(::catalogRow)
        val imported = Store().importCsv(false, rows)
        assertEquals(latte.modifierGroups, imported.item(latte.id).modifierGroups)
        val extra = ModifierChoice("Ukuran XL", price = 5000)
        val menu = latte.copy(modifierGroups = listOf(ModifierGroup("Ukuran", listOf(extra), required = true)))
        val cart = base.put(menu).add(menu, setOf(extra.id))
        val sale = cart.pay(cart.draft.id, "QRIS", cart.draft.total)
        assertEquals("Belum lengkap", report(sale, day, day).getValue("Laba Rugi")[2][1])
    }
}
