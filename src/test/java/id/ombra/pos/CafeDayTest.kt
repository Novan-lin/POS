package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class CafeDayTest {
    @Test fun fullCafeDayReconcilesExactly() {
        val milk = Item("Susu", "Bahan baku", 1, cost = 10, stock = 2000, unit = "ml")
        val latte = Item("Latte", "Coffee", 20000, recipe = mapOf(milk.id to 150))
        val fries = Item("Fries", "Makanan", 18000, cost = 7000, stock = 10)
        val water = Item("Air", "Minum", 5000, cost = 2000, stock = 10)
        val bundle = Item("Paket", "Paket", 32000, parts = mapOf(latte.id to 1, fries.id to 1))
        val guest = Customer("Uji Tamu", "0812345")
        val member = Customer("Uji Member", "0812346", true)
        val owner = Staff("Owner", "Owner", "salt-owner", ByteArray(32))
        val cashier = Staff("Kasir", "Kasir", "salt-cashier", ByteArray(32))
        val cash2 = Staff("Kasir 2", "Kasir", "salt-cashier-2", ByteArray(32))
        val day = now().take(10)
        var s = Store(rules = Rules(features = Rules().features + "Shift", member = 10), staff = listOf(owner, cashier, cash2))
            .put(milk).put(latte).put(fries).put(water).put(bundle).putClient(guest).putClient(member)
            .attendance(cashier.name, null).startShift(cashier.name, 100000)
        val firstShift = s.activeShift!!.id
        s = s.selectClient(guest).add(latte).add(latte).add(fries)
        s = s.pay(s.draft.id, "Cash", 100000, cashier.name, saveChange = 20000)
        assertEquals(20000L, s.walletBalance(guest.id))
        s = s.switchType(true).add(bundle).let { it.pay(it.draft.id, "QRIS", 32000, cashier.name) }
        s = s.add(water).add(latte)
        val mixedId = s.draft.id
        s = s.pay(mixedId, "Kombinasi", 20000, cashier.name, qris = 10000)
        s = s.selectClient(member).chooseTable("03").add(latte).add(fries).applyDiscount(15, 0)
        assertEquals(32300L, s.draft.total)
        s = s.saveBill().moveTable("03", "04")
        val held = s.open.single()
        s = s.advanceKitchen(held)
        assertEquals("", s.open.single().paid)
        s = s.chooseTable("04").let { it.pay(it.draft.id, "Cash", 32300, cashier.name) }
        assertEquals(3L, s.points(member.id))
        s = s.selectClient(guest).add(bundle)
        val debtId = s.draft.id
        s = s.pay(debtId, "Kasbon", 10000, cashier.name)
        assertEquals(22000L, s.history.single { it.id == debtId }.balance)
        s = s.collect(debtId, 12000, "QRIS", cashier.name).collect(debtId, 10000, "Cash", cashier.name)
        s = s.selectClient(guest).add(latte).let { it.pay(it.draft.id, "Saldo", 0, cashier.name, saldo = 20000) }
        assertEquals(0L, s.walletBalance(guest.id))
        s = s.refund(mixedId, "Uji retur air", setOf(water.id), owner.name)
        s = s.copy(expenses = listOf(Expense("Listrik", "Operasional", 5000, "Kas", day, false, "", shift = firstShift)))
        s = s.adjustStock(milk.id, "Rusak", 100, "tumpah", owner.name)
        s = s.adjustStock(milk.id, "Masuk", baseUnits("1", "L", "ml")!!, "beli", owner.name)
        s = s.completeKitchen(s.kitchenOrders(false)).finishTable("04")
        val balance = s.expected(s.activeShift!!)
        assertEquals(225300L, balance)
        s = s.closeShift(cashier.name, balance)
        s = s.attendance(cashier.name, s.logs.first { it.who == cashier.name && it.event == "Absen masuk" })
        s = s.attendance(cash2.name, null).startShift(cash2.name, 20000).closeShift(cash2.name, 20000)
        assertEquals(1850, s.item(milk.id).stock)
        assertEquals(6, s.item(fries.id).stock)
        assertEquals(10, s.item(water.id).stock)
        assertEquals(6, s.history.size)
        val book = report(s, day, day)
        assertEquals(199300L, book.getValue("Ringkasan")[2][1])
        assertEquals(25000L, book.getValue("Ringkasan")[3][1])
        assertEquals(174300L, book.getValue("Ringkasan")[4][1])
        assertEquals(130300L, book.getValue("Pembayaran")[0][1])
        assertEquals(44000L, book.getValue("Pembayaran")[1][1])
        assertEquals(38500L, book.getValue("Laba Rugi")[1][1])
        assertEquals(130800L, book.getValue("Laba Rugi")[2][1])
        assertEquals(1, book.getValue("Piutang").size)
        assertEquals(0L, book.getValue("Saldo titipan").last().last())
        assertEquals(225300L, s.expectedAllShifts()[firstShift])
        assertEquals(20000L, s.expected(s.shifts.first()))
        s.validate()
        assertEquals(s, restore(backup(s, "daytest123"), "daytest123").store)
    }
}
