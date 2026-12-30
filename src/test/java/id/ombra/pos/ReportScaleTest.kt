package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.math.BigInteger
import java.util.zip.ZipInputStream

class ReportScaleTest {
    @Test fun ingredientUnitsBeyondIntAreExactAndExportAsNumber() {
        val raw = Item("Bahan", "Bahan baku", 1, cost = 1, stock = 0, unit = "g")
        val menu = Item("Menu", "Makanan", 400000, recipe = mapOf(raw.id to 300000))
        val day = "2026-12-30"
        val one = Line(menu.id, menu.name, menu.price, listOf(Part(raw.id, raw.name, 300000, 1)))
        val history = List(10000) { n ->
            Bill(id = "test-$n", paid = "$day 12:00:00", method = "Cash", received = menu.price, lines = listOf(one))
        }
        val base = Store(items = listOf(raw, menu), history = history)
        val book = report(base, day, day)
        assertEquals(BigInteger("3000000000"), book.getValue("Bahan")[1][2])
        assertEquals(3000000000L, book.getValue("Laba Rugi")[1][1])
        val output = ByteArrayOutputStream()
        excel(book, output)
        val sheet = "xl/worksheets/s${book.keys.indexOf("Bahan") + 1}.xml"
        var xml = ""
        ZipInputStream(output.toByteArray().inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == sheet) { xml = zip.readBytes().decodeToString(); break }
            }
        }
        assertTrue(xml.contains("<v>3000000000</v>"))
        val refund = history.first().copy(reversed = "$day 14:00:00", returned = setOf(raw.id))
        val adjusted = report(base.copy(history = listOf(refund) + history.drop(1)), day, day)
        assertEquals(BigInteger("2999700000"), adjusted.getValue("Bahan")[1][2])
    }
}
