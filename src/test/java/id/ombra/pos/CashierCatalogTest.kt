package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class CashierCatalogTest {
    @Test fun ingredientsStayInInventoryButNotInCashierCategoriesOrScans() {
        val milk = Item("Susu", "Bahan baku", 1, unit = "ml", barcode = "001", expiry = "2025-01-01")
        val beans = Item("Biji kopi", "Gudang", 1, unit = "g", barcode = "002")
        val legacy = Item("Gula", "BAHAN BAKU", 1, barcode = "003")
        val store = Store(shop = Shop(groups = listOf("Bahan baku", "Gudang", "BAHAN BAKU")),
            items = listOf(milk, beans, legacy))
        assertEquals(listOf("Semua"), store.catalogCategories())
        assertTrue(store.items.none(store::inCatalog))
        store.items.forEach { assertNull(store.scanProduct(it.barcode)) }
        assertEquals(listOf(milk), store.expiryWarnings(java.time.LocalDate.of(2025, 1, 1)))
    }

    @Test fun sharedCategoryStillShowsFinishedProductsIncludingSoldOut() {
        val beans = Item("Biji kopi", "Coffee", 1, unit = "g")
        val latte = Item("Latte", "Coffee", 18000, stock = 0, recipe = mapOf(beans.id to 10))
        val store = Store(items = listOf(beans, latte))
        assertEquals(listOf("Semua", "Coffee"), store.catalogCategories())
        assertEquals(listOf(latte), store.items.filter(store::inCatalog))
    }
}
