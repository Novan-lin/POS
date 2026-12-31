package id.ombra.pos

import android.content.DialogInterface
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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
        activity.setContent {
            OmbraTheme {
                if (name == "font") CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) { App(vm) }
                else App(vm)
            }
        }
        settle()
        capture(activity.window.decorView, name)
        if (name == "tablet") {
            val member = Customer("Asep", "08123456789", true)
            val start = Store(items = menu, rules = Rules(points = PointPolicy(value = 500)))
                .putClient(member).selectClient(member).add(menu[0]).add(menu[0])
            val account = start.pay(start.draft.id, "Cash", 36000)
            val order = account.selectClient(member).add(menu[0])
            activity.setContent {
                OmbraTheme {
                    Surface(Modifier.fillMaxSize()) {
                        Row(Modifier.padding(20.dp), horizontalArrangement = gap) {
                            Column(Modifier.weight(1f), verticalArrangement = gap) {
                                LoyaltySettings(account, vm)
                            }
                            Column(Modifier.width(410.dp), verticalArrangement = gap) {
                                Cart(order, vm) {}
                            }
                        }
                    }
                }
            }
            settle()
            capture(activity.window.decorView, "loyalty")
        }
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
            activity.setContent {
                OmbraTheme {
                    if (name == "font") CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 1.5f)) {
                        Payment(store, vm, "Cash") {}
                    } else Payment(store, vm, "Cash") {}
                }
            }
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
            repeat(5) { settle(); Thread.sleep(50) }
            capture(activity.window.decorView, "report")
            activity.setContent { OmbraTheme { Payment(store, vm, "Kombinasi") {} } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "mixed")
            activity.setContent { OmbraTheme { SplitBillPicker(store.draft, {}) {} } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "split")
            val milk = Item("Susu segar", "Bahan baku", 1, cost = 12, stock = 1500, unit = "ml")
            val special = Item("Lotus Latte", "Coffee", 24000, favorite = true, recipe = mapOf(milk.id to 150),
                modifierGroups = listOf(ModifierGroup("Suhu", listOf(ModifierChoice("Panas"), ModifierChoice("Es")), required = true),
                    ModifierGroup("Ukuran", listOf(ModifierChoice("Besar", 5000, ingredient = milk.id, quantity = 50)))))
            val sample = paid.put(milk).put(special).putClient(Customer("Member Uji", "08123456", true))
            activity.setContent { OmbraTheme { ModifierPicker(sample, special, dismiss = {}) { _, _ -> } } }
            settle()
            capture(ShadowDialog.getLatestDialog().window!!.decorView, "modifier")
            val screens: List<Pair<String, @Composable () -> Unit>> = listOf(
                "products" to { Products(sample, vm) },
                "inventory" to { Inventory(sample, vm) },
                "expenses" to { Expenses(sample, vm) },
                "customers" to { Customers(sample, vm) {} },
                "kitchen" to { Kitchen(sample, vm) },
                "team" to { Team(sample, vm) },
                "shifts" to { Shifts(sample, vm) },
                "settings" to { Settings(sample, vm) },
                "tables" to { TablesScreen(sample, vm) {} },
                "history" to { Orders(sample, vm, false) {} },
                "open-bill" to { Orders(sample, vm, true) {} },
                "onboarding" to { OwnerOnboarding(Store(), vm) },
            )
            screens.forEach { (title, body) ->
                activity.setContent {
                    OmbraTheme {
                        Surface(Modifier.fillMaxSize()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = gap) {
                                Title(title)
                                body()
                            }
                        }
                    }
                }
                settle()
                capture(activity.window.decorView, "screen-$title")
            }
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

class Compact1024PreviewTest : TabletRender() {
    @Config(qualifiers = "w1024dp-h600dp-land-mdpi") @Test fun tablet1024() = render("tablet1024")
}

class Desktop1366PreviewTest : TabletRender() {
    @Config(qualifiers = "w1366dp-h768dp-land-mdpi") @Test fun tablet1366() = render("tablet1366")
}

class Large1920PreviewTest : TabletRender() {
    @Config(qualifiers = "w1920dp-h1080dp-land-mdpi") @Test fun tablet1920() = render("tablet1920")
}

class LargeFontPreviewTest : TabletRender() {
    @Config(qualifiers = "w960dp-h600dp-land-hdpi") @Test fun fontScale() = render("font")
}
