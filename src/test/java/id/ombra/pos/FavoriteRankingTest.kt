package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class FavoriteRankingTest {
    @Test fun rankAndFavoriteWithHiddenIngredientsAndRefunds() {
        val day = LocalDate.of(2026, 12, 30)
        val latte = Item("Latte", "Coffee", 20000, favorite = true)
        val tea = Item("Teh", "Minum", 10000)
        val milk = Item("Susu", "Bahan baku", 1, stock = 100, unit = "ml", favorite = true)
        fun sold(p: Item, qty: Int, date: String, reversed: String = "") = Bill(
            lines = listOf(Line(p.id, p.name, p.price, listOf(Part(p.id, p.name, 1, p.cost)), qty)),
            paid = date, method = "Cash", reversed = reversed
        )
        val s = Store(items = listOf(latte, tea, milk), history = listOf(
            sold(latte, 2, "2026-12-01 10:00"), sold(tea, 4, "2026-12-30 10:00"),
            sold(latte, 20, "2026-11-30 10:00"), sold(latte, 5, "2026-12-30 10:00", "2026-12-30 11:00"),
            sold(latte, 20, ""), sold(milk, 100, "2026-12-30 10:00")
        ))
        val rank = s.bestSellerUnits(day)
        assertEquals(2L, rank[latte.id])
        assertEquals(listOf(tea, latte), s.filteredCatalog("Semua", "", "Terlaris 30 hari", rank))
        assertEquals(listOf(latte), s.filteredCatalog("Semua", "", "Favorit", rank))
        assertEquals(listOf(latte), s.filteredCatalog("Coffee", "lat", "Terlaris 30 hari", rank))
    }

    @Test fun favoritePersistsAcrossCatalogAndLegacyTemplate() {
        val p = Item("Latte", "Coffee", 20000, favorite = true)
        val store = Store().importCsv(false, listOf(catalogHeader, catalogRow(p)))
        assertTrue(store.items.single().favorite)
        val old = Store().importCsv(false, listOf(catalogHeader.substringBeforeLast(';').substringBeforeLast(';'), catalogRow(p).substringBeforeLast(';').substringBeforeLast(';')))
        assertFalse(old.items.single().favorite)
        assertTrue(storeJson.decodeFromString<Store>(storeJson.encodeToString(Store.serializer(), store)).items.single().favorite)
    }
}
