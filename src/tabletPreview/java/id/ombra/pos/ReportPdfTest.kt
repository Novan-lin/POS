package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportPdfTest {
    @Test fun actualPdfExportProducesDocument() {
        // Probe the Android native API itself first. Robolectric 4.14 can return
        // a closed PdfDocument even before the app's renderer is invoked.
        val probe = android.graphics.pdf.PdfDocument()
        try {
            val page = probe.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(100, 100, 1).create())
            probe.finishPage(page)
        } catch (e: IllegalStateException) {
            if (e.message != "document is closed!") throw e
            org.junit.Assume.assumeNoException("Native PdfDocument unsupported by this Robolectric runtime; verify on Android device.", e)
        } finally { runCatching { probe.close() } }
        val p = Item("Uji kopi", "Coffee", 20000, cost = 5000)
        val s = Store().put(p).add(p).let { it.pay(it.draft.id, "Cash", 20000) }
        val day = now().take(10)
        val bytes = ByteArrayOutputStream()
        pdf(report(s, day, day), "Ombra QA", bytes)
        val result = bytes.toByteArray()
        assertTrue(result.size > 1000)
        assertTrue(result.take(5).toByteArray().decodeToString().startsWith("%PDF"))
        val dir = File(System.getProperty("ombra.previewDir")!!).apply { mkdirs() }
        File(dir, "qa-report.pdf").writeBytes(result)
    }
}
