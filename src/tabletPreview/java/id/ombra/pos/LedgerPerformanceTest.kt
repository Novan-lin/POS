package id.ombra.pos

import android.content.Context
import androidx.room.Room
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LedgerPerformanceTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private fun database(name: String) = Room.databaseBuilder(context, Ledger::class.java, name)
        .allowMainThreadQueries().build()

    @Test fun realisticDatasetMeasurements() {
        val output = mutableListOf("transaksi,load_ms,search_100_ms,pay_and_persist_ms,history_filter_100_ms,report_ms,xlsx_ms,pdf_layout_ms,backup_ms,restore_ms,db_bytes_including_wal,heap_used_bytes")
        val day = now().take(10)
        val products = List(50) { n -> Item("Menu $n", "Coffee", 20000L + n * 100, cost = 6000) }
        for (size in listOf(1000, 5000, 10000)) {
            val name = "scale-${size}-${uid()}.db"
            val rows = List(size) { n ->
                val p = products[n % products.size]
                val method = if (n % 2 == 0) "Cash" else "QRIS"
                val at = "$day 10:${(n % 60).toString().padStart(2,'0')}:00"
                Bill(id = "scale-$size-$n", paid = at, method = method, received = p.price,
                    lines = listOf(Line(p.id, p.name, p.price, listOf(Part(p.id, p.name, 1, p.cost)))),
                    collections = listOf(Settlement(p.price, method, at, "", "Uji")))
            }
            val seed = Store(items = products, history = rows)
            try {
                database(name).useLedger { it.save(Store(), seed) }
                var loaded: Store? = null
                var loadNs = 0L
                database(name).useLedger { ledger ->
                    loadNs = measureNanoTime { loaded = ledger.read() }
                    val current = loaded!!
                    assertEquals(size, current.history.size)
                    val searchNs = measureNanoTime {
                        repeat(100) { assertTrue(current.filteredCatalog("Semua", "Menu 1", "Semua menu", emptyMap()).isNotEmpty()) }
                    }
                    var next = current
                    val payNs = measureNanoTime {
                        val cart = current.add(products.first())
                        next = cart.pay(cart.draft.id, "Cash", cart.draft.total)
                        ledger.save(current, next)
                    }
                    assertEquals(size + 1, ledger.read().history.size)
                    val historyNs = measureNanoTime {
                        repeat(100) { assertEquals(size + 1, next.history.count { it.paid.isNotBlank() }) }
                    }
                    var book: Map<String, Rows> = emptyMap()
                    val reportNs = measureNanoTime { book = report(next, day, now().take(10)) }
                    assertEquals(rows.sumOf { it.total } + products.first().price, book.getValue("Ringkasan")[4][1])
                    val xlsxNs = measureNanoTime {
                        val bytes = ByteArrayOutputStream()
                        excel(book, bytes)
                        assertTrue(bytes.size() > 100)
                    }
                    val pdfLayoutNs = measureNanoTime {
                        var pageCount = 0
                        layoutPdf(book, { it.chunked(80) }) { pageCount++ }
                        assertTrue(pageCount > 0)
                    }
                    var encrypted: ByteArray = byteArrayOf()
                    val backupNs = measureNanoTime { encrypted = backup(next, "scale12345") }
                    val restoreNs = measureNanoTime { assertEquals(next, restore(encrypted, "scale12345").store) }
                    val runtime = Runtime.getRuntime()
                    val heapUsed = runtime.totalMemory() - runtime.freeMemory()
                    val dbFile = context.getDatabasePath(name)
                    val dbBytes = listOf(dbFile, File(dbFile.path + "-wal"), File(dbFile.path + "-shm")).sumOf { it.length() }
                    val ms = listOf(loadNs, searchNs, payNs, historyNs, reportNs, xlsxNs, pdfLayoutNs, backupNs, restoreNs).map { it / 1_000_000 }
                    output += (listOf(size) + ms + dbBytes + heapUsed).joinToString(",")
                }
            } finally { context.deleteDatabase(name) }
        }
        val dir = File(System.getProperty("ombra.previewDir")!!).apply { mkdirs() }
        File(dir, "performance.csv").writeText(output.joinToString("\n") + "\n")
        println(output.joinToString("\n"))
    }
}
