package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class TabletLayoutTest {
    @Test fun columnsFitAtBoundaries() {
        for (width in listOf(600, 800, 839, 840, 900, 960, 1024, 1090, 1280, 1440, 1920)) {
            for (scale in listOf(1f, 1.25f, 1.5f, 2f)) {
                for (collapsed in listOf(false, true)) {
                    val layout = tabletLayout(width, scale, collapsed)
                    if (layout.dual) {
                        val nav = if (layout.labels) 185 else 74
                        assertTrue(width - nav - layout.cartWidth - 38 >= 390)
                        assertTrue(layout.cartWidth in 330..480)
                    }
                    if (collapsed || !layout.dual) assertFalse(layout.labels)
                }
            }
        }
        assertTrue(tabletLayout(1280, 1.5f, false).dual)
        assertFalse(tabletLayout(800, 1f, false).dual)
    }

    @Test fun optionsReachKitchenAndReceipt() {
        val coffee = Item("Latte", "Coffee", 18000, stock = 3)
        val cart = Store().put(coffee).chooseTable("01").add(coffee)
        val first = cart.updateOption(cart.draft, 0, " Es ")
        val both = first.add(coffee)
        val order = both.updateOption(both.draft, 1, "Panas").saveBill().chooseTable("01")
        assertEquals(listOf("Es", "Panas"), order.draft.lines.map { it.option })
        val paid = order.pay(order.draft.id, "Cash", 36000)
        for (kitchen in listOf(true, false)) {
            val text = receiptText(paid.shop, paid.history.single(), kitchen)
            assertTrue(text.contains("* Es") && text.contains("* Panas"))
        }
        assertEquals(1, paid.item(coffee.id).stock)
        assertThrows(IllegalArgumentException::class.java) {
            both.updateOption(cart.draft, 0, "Salah")
        }
    }

    @Test fun notesPreserveBulkPriceAndRecalculateOnRemoval() {
        val coffee = Item("Latte", "Coffee", 18000, bulkQty = 2, bulkPrice = 15000)
        val one = Store().put(coffee).add(coffee)
        val pair = one.updateOption(one.draft, 0, "Es").add(coffee)
        assertEquals(30000L, pair.draft.total)
        assertEquals(18000L, pair.quantity(0, -1).draft.total)
        assertEquals(2, pair.add(coffee).draft.lines.size)
        assertEquals(45000L, pair.add(coffee).draft.total)
    }

    @Test fun categoryMenuNeverCutsTheLastButton() {
        val sizes = listOf(72, 84, 106, 94, 78, 95)
        assertEquals(sizes.indices.toList(), visibleCategories(sizes, 0, 72, 569, 8, 0))
        for (width in 200..568) for (active in sizes.indices) {
            val shown = visibleCategories(sizes, active, sizes[active], width, 8, 112)
            assertTrue(shown.isEmpty() || active in shown)
            assertTrue(shown.sumOf { sizes[it] + 8 } + 112 <= width)
            assertEquals(shown.distinct(), shown)
        }
        assertEquals(listOf(0, 1, 9), visibleCategories(sizes.take(4), 9, 94, 390, 8, 112))
        assertTrue(visibleCategories(sizes, 12, 900, 500, 8, 112).isEmpty())
    }

    @Test fun calendarShowsIndonesianDates() {
        assertEquals("29 Feb 2028", dateLabel("2028-02-29"))
        assertEquals("1 Mei 2026", dateLabel("2026-05-01"))
        assertEquals("31 Des 2026", dateLabel("2026-12-31"))
    }
}
