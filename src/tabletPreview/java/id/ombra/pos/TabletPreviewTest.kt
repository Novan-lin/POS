package id.ombra.pos

import android.content.DialogInterface
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import java.io.File
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-mdpi")
abstract class TabletRender {
    private fun settle() {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(350))
    }

    private fun capture(view: View, name: String) {
        settle()
        assertTrue(view.width > 200 && view.height > 200)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(System.getProperty("ombra.previewDir")!!).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        val colors =
            (0 until view.height step 5).flatMap { y ->
                (0 until view.width step 5).map { x -> bitmap.getPixel(x, y) }
            }
        assertTrue("Empty render: $name", colors.distinct().size > 25)
    }

    protected fun render(name: String) {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val vm = ViewModelProvider(activity)[Register::class.java]
        val menu =
            listOf(
                Item("Ombra Latte", "Coffee", 18000),
                Item("Ombra Pist", "Coffee", 22000),
                Item("Americano", "Coffee", 15000),
                Item("Cappuccino", "Coffee", 21000),
                Item("Matcha Latte", "Non Coffee", 24000),
                Item("Lemon Tea", "Non Coffee", 14000, stock = 0),
                Item("Croissant", "Makanan", 22000),
                Item("Roti bakar", "Makanan", 16000),
            )
        val shop = Shop(groups = Shop().groups + listOf("Bahan baku", "Minuman spesial musiman"))
        val store = Store(items = menu, shop = shop).chooseTable("03").add(menu[0]).add(menu[0]).add(menu[1])
        for (step in 1..150) {
            settle()
            if (vm.data != null) break
            Thread.sleep(20)
        }
        vm.edit { store }
        for (step in 1..150) {
            settle()
            if (vm.data == store) break
            Thread.sleep(20)
        }
        assertEquals(vm.message, store, vm.data)
        activity.setContent { OmbraTheme { App(vm) } }
        settle()
        capture(activity.window.decorView, name)
        if (name == "compact") {
            activity.setContent {
                OmbraTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val groups = listOf("Semua") + shop.groups
                            for (width in listOf(360, 480, 610, 850)) {
                                Title("Katalog $width dp", 16)
                                Box(Modifier.width(width.dp)) { CategoryBar(groups, "Semua") {} }
                                Box(Modifier.width(width.dp)) { CategoryBar(groups, groups.last()) {} }
                            }
                        }
                    }
                }
            }
            settle()
            capture(activity.window.decorView, "category-widths")
        }
        if (name != "portrait") {
            activity.setContent { OmbraTheme { Payment(store, vm, "Cash") {} } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "$name-cash")
        }
        if (name == "tablet") {
            activity.setContent { OmbraTheme { Payment(store, vm, "QRIS") {} } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "qris")
            val paid = store.pay(store.draft.id, "Cash", 100000)
            activity.setContent { OmbraTheme { ReceiptSummary(paid, paid.history.first(), vm) } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "receipt")
            activity.setContent {
                OmbraTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = gap) {
                            Title("Laporan")
                            Reports(paid, vm) {}
                        }
                    }
                }
            }
            settle()
            capture(activity.window.decorView, "report")
        }
        var picked = "2028-01-20"
        val calendar = calendarDialog(activity, picked) { picked = it }
        calendar.show()
        assertEquals(0, calendar.datePicker.month)
        calendar.updateDate(2028, 1, 29)
        capture(calendar.window!!.decorView, "$name-calendar")
        calendar.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        settle()
        assertEquals("2028-02-29", picked)
        val cancel = calendarDialog(activity, picked) { picked = it }
        cancel.show()
        cancel.updateDate(2028, 2, 12)
        cancel.getButton(DialogInterface.BUTTON_NEGATIVE).performClick()
        settle()
        assertEquals("2028-02-29", picked)
        controller.pause().stop().destroy()
    }

}

class WideTabletPreviewTest : TabletRender() {
    @Test fun tablet() = render("tablet")
}

class SmallTabletPreviewTest : TabletRender() {
    @Config(qualifiers = "w960dp-h600dp-land-mdpi") @Test fun compact() = render("compact")
}

class PortraitTabletPreviewTest : TabletRender() {
    @Config(qualifiers = "w800dp-h1280dp-port-mdpi") @Test fun portrait() = render("portrait")
}
