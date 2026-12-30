package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class PdfLayoutTest {
    @Test fun longRowsPaginateWithoutLosingAmountsOrSections() {
        val rows: Rows = List(150) { n -> listOf("Trx-$n", "Nama produk yang panjang untuk uji pembungkus baris", 123456L) }
        val pages = mutableListOf<List<PdfLine>>()
        layoutPdf(linkedMapOf("Transaksi" to rows, "Ringkasan" to listOf(listOf("Total", 18518400L))),
            { text -> text.chunked(35) }) { pages += it }
        assertTrue(pages.size > 3)
        assertTrue(pages.all { page -> page.isNotEmpty() && page.all { it.y in 62..804 } && page.zipWithNext().all { it.first.y < it.second.y } })
        val all = pages.flatten()
        assertEquals(listOf("Transaksi", "Ringkasan"), all.filter { it.heading }.map { it.text })
        val joined = all.joinToString("") { it.text }
        repeat(150) { assertTrue(joined.contains("Trx-$it")) }
        assertTrue(joined.contains("Rp18.518.400"))
    }
}
