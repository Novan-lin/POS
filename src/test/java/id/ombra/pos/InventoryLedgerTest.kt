package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class InventoryLedgerTest {
    @Test fun conversionsAreExactAndDimensionSafe() {
        assertEquals(1250, baseUnits("1,25", "kg", "g"))
        assertEquals(1, baseUnits("0.001", "L", "ml"))
        assertEquals(500, baseUnits("500", "ml", "ml"))
        assertEquals(0, baseUnits("0", "pcs", "pcs"))
        assertNull(baseUnits("1", "kg", "ml"))
        assertNull(baseUnits("0.0001", "kg", "g"))
        assertNull(baseUnits("1.2", "pcs", "pcs"))
        assertNull(baseUnits("99999999999", "kg", "g"))
        assertNull(baseUnits("2.0,0", "L", "ml"))
    }

    @Test fun adjustmentsKeepReservationsAndLogUnchangedOpname() {
        val milk = Item("Susu", "Bahan baku", 1, stock = 300, unit = "ml")
        val latte = Item("Latte", "Coffee", 20000, recipe = mapOf(milk.id to 150))
        val initial = Store().put(milk).put(latte)
        val held = initial.add(latte).let { it.copy(draft = it.draft.copy(customer = "Uji")).saveBill() }
        assertThrows(IllegalArgumentException::class.java) {
            held.adjustStock(milk.id, "Rusak", 151, "tumpah", "Owner")
        }
        val corrected = held.adjustStock(milk.id, "Rusak", 100, "tumpah", "Owner")
        assertEquals(200, corrected.item(milk.id).stock)
        assertEquals(0L, corrected.productionCapacity(latte))
        val unchanged = corrected.adjustStock(milk.id, "Hitung fisik", 200, "opname", "Owner")
        assertEquals(200, unchanged.changes.first().before)
        assertEquals(200, unchanged.changes.first().after)
        assertTrue(unchanged.logs.first().event.contains("Hitung fisik"))
        assertEquals(1450, unchanged.adjustStock(milk.id, "Masuk", baseUnits("1.25", "L", "ml")!!, "beli", "Owner").item(milk.id).stock)
    }
}
