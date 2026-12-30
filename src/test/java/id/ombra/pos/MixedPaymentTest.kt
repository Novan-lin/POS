package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class MixedPaymentTest {
    private val product = Item("Kopi", "Coffee", 58000, cost = 13000, stock = 10)
    private val guest = Customer("Uji", "08123456")
    private val initial = Store(rules = Rules(features = Rules().features + "Shift"))
        .put(product).putClient(guest).startShift("Kasir", 100000)
    private val day = now().take(10)

    @Test fun splitMethodsOneInvoiceAndRefund() {
        val cart = initial.add(product)
        val id = cart.draft.id
        val paid = cart.pay(id, "Kombinasi", 50000, "Kasir", qris = 18000)
        val bill = paid.history.single()
        assertEquals(58000L, bill.total)
        assertEquals(40000L, bill.cashPart)
        assertEquals(18000L, bill.qrisPart)
        assertEquals(10000L, bill.cashChange)
        assertEquals(140000L, paid.expected(paid.activeShift!!))
        assertEquals(9, paid.item(product.id).stock)
        assertEquals(40000L, report(paid, day, day).getValue("Pembayaran")[0][1])
        assertEquals(18000L, report(paid, day, day).getValue("Pembayaran")[1][1])
        assertTrue(receiptText(paid.shop, bill).contains("Cash Rp40.000"))
        assertTrue(receiptText(paid.shop, bill).contains("QRIS Rp18.000"))
        assertThrows(IllegalArgumentException::class.java) {
            paid.pay(id, "Kombinasi", 50000, "Kasir", qris = 18000)
        }
        val refunded = paid.refund(id, "Uji", setOf(product.id), "Kasir")
        assertEquals(100000L, refunded.expected(refunded.activeShift!!))
        assertEquals(10, refunded.item(product.id).stock)
        assertEquals(0L, report(refunded, day, day).getValue("Pembayaran")[0][1])
        assertEquals(0L, report(refunded, day, day).getValue("Pembayaran")[1][1])
        assertEquals(0L, report(refunded, day, day).getValue("Ringkasan")[4][1])
        assertEquals(refunded, restore(backup(refunded, "testing123"), "testing123").store)
    }

    @Test fun balanceAndChangeSavedWithMixedPayment() {
        val funded = initial.moveWallet(guest.id, 40000, "Kasir", true, "deposit")
        val cart = funded.selectClient(guest).add(product)
        val sale = cart.pay(cart.draft.id, "Kombinasi", 20000, "Kasir", saldo = 40000, saveChange = 8000, qris = 10000)
        val bill = sale.history.single()
        assertEquals(40000L, bill.saldoUsed)
        assertEquals(8000L, bill.cashPart)
        assertEquals(10000L, bill.qrisPart)
        assertEquals(4000L, bill.cashChange)
        assertEquals(8000L, sale.walletBalance(guest.id))
        assertEquals(156000L, sale.expected(sale.activeShift!!))
        sale.validate()
        val refund = sale.refund(bill.id, "Uji", emptySet(), "Kasir")
        assertEquals(48000L, refund.walletBalance(guest.id))
        assertEquals(148000L, refund.expected(refund.activeShift!!))
        refund.validate()
    }

    @Test fun invalidAmountsAndDisabledQrisRejected() {
        val cart = initial.add(product)
        val id = cart.draft.id
        for (qris in listOf(-1L, 0L, 58000L, 58001L)) {
            assertThrows(IllegalArgumentException::class.java) { cart.pay(id, "Kombinasi", 60000, qris = qris) }
        }
        assertThrows(IllegalArgumentException::class.java) { cart.pay(id, "Kombinasi", 39999, qris = 18000) }
        assertThrows(IllegalArgumentException::class.java) { cart.pay(id, "Cash", 60000, qris = 1) }
        val disabled = cart.copy(rules = cart.rules.copy(features = cart.rules.features - "QRIS"))
        assertThrows(IllegalArgumentException::class.java) { disabled.pay(id, "Kombinasi", 50000, qris = 18000) }
        val valid = cart.pay(id, "Kombinasi", 40000, qris = 18000)
        val malformed = valid.copy(history = listOf(valid.history.single().copy(collections = valid.history.single().collections.dropLast(1))))
        assertThrows(IllegalArgumentException::class.java) { malformed.validate() }
    }
}
