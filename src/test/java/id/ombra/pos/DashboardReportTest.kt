package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger

class DashboardReportTest {
    @Test fun metricsSeparateProfitReceiptsAndLiabilities() {
        val p = Item("Latte", "Coffee", 20000, cost = 5000)
        val q = Item("Teh", "Minum", 10000, cost = 2000)
        val customer = Customer("Uji", "08123")
        val initial = Store(rules = Rules(features = Rules().features + "Shift")).put(p).put(q).putClient(customer)
            .startShift("Owner", 100000)
        val first = initial.add(p).let { it.pay(it.draft.id, "Cash", 20000) }
        val funding = first.moveWallet(customer.id, 10000, "Owner", true, "topup")
        val debt = funding.selectClient(customer).add(p).let { it.pay(it.draft.id, "Kasbon", 5000) }
        val day = now().take(10)
        val final = debt.copy(expenses = listOf(Expense("Listrik", "Umum", 3000, "Kas", day, false, "", shift = debt.activeShift!!.id)))
        val book = report(final, day, day)
        val metrics = book.getValue("Indikator").associate { it.first() to it.last() }
        assertEquals(40000L, book.getValue("Ringkasan")[4][1])
        assertEquals(35000L, book.getValue("Pembayaran")[0][1])
        assertEquals(15000L, metrics["Piutang akhir periode"])
        assertEquals(10000L, metrics["Saldo titipan akhir periode"])
        assertEquals(30000L, metrics["Estimasi laba kotor"])
        assertEquals(27000L, metrics["Estimasi hasil operasional"])
        assertEquals("Latte", book.getValue("Terlaris")[1][0])
        assertEquals("Teh", book.getValue("Kurang laku")[1][0])
        assertEquals(BigInteger.ZERO, book.getValue("Kurang laku")[1][3])
        assertEquals(132000L, final.expected(final.activeShift!!))
        assertEquals(final.expected(final.activeShift!!), final.expectedAllShifts()[final.activeShift!!.id])
        assertEquals(0L, book.getValue("Perbandingan")[1][1])
    }

    @Test fun extremeCostDoesNotWrapIntoFalseProfit() {
        val raw = Item("Bahan", "Bahan baku", 1, cost = 999999999, stock = 0, unit = "g")
        val p = Item("Menu", "Makanan", 1, recipe = mapOf(raw.id to 999999))
        val day = "2026-12-30"
        val line = Line(p.id, p.name, 1, listOf(Part(raw.id, raw.name, 999999, raw.cost)))
        val history = List(10000) { n -> Bill(id = "extreme-$n", lines = listOf(line), paid = "$day 10:00", method = "Cash", received = 1) }
        val book = report(Store(items = listOf(raw,p), history = history), day, day)
        assertEquals("Nominal melebihi batas", book.getValue("Laba Rugi")[1][1])
        assertEquals("Nominal melebihi batas", book.getValue("Laba Rugi")[2][1])
    }
}
