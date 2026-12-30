package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    @Test fun completeCatalogRoundTripInDependencyOrder() {
        val milk = Item("Susu; \"Segar\"", "Bahan", 1, 12, 500, minimum=20, unit="ml", expiry="2027-01-05")
        val latte = Item("=Promo", "Coffee", 25000, recipe=mapOf(milk.id to 150), barcode="0899", taxRate=10, bulkQty=3, bulkPrice=22000)
        val pack = Item("Duo", "Paket", 44000, parts=mapOf(latte.id to 2), active=false)
        val source = Store().put(milk).put(latte).put(pack)
        val rows = listOf(catalogHeader) + source.items.reversed().map(::catalogRow)
        val imported = Store().importCsv(false,rows)
        assertEquals(source.items.associateBy { it.id }, imported.items.associateBy { it.id })
        assertEquals(500, imported.item(milk.id).stock)
        assertTrue(catalogRow(latte).startsWith("'=Promo"))
        imported.validate()
        assertThrows(IllegalArgumentException::class.java) { imported.importCsv(false, rows) }
        val broken = listOf(catalogHeader, catalogRow(pack), catalogRow(milk))
        assertThrows(IllegalArgumentException::class.java) { Store().importCsv(false,broken) }
        assertEquals(3, imported.items.size)
    }
    @Test fun legacyTemplatesRemainUsable() {
        val item = Store().importCsv(false,listOf(header(false), "\"Air; dingin\";Minum;2000;;3;0899")).items.single()
        assertEquals("Air; dingin",item.name)
        assertEquals("0899",item.barcode)
        val c = Store().importCsv(true,listOf(header(true), "Dina;+628123;1")).customers.single()
        assertEquals("08123",c.phone)
        assertThrows(IllegalArgumentException::class.java) { Store().importCsv(false,listOf(header(false), "\"rusak;Minum;12000;;;")) }
    }
}
