package id.ombra.pos

import org.junit.Assert.*
import org.junit.Test

class WalletTest {
    private val item = Item("Menu uji", "Test", 58000, 10000)
    private val customer = Customer("Demo", "08123456")
    private val base = Store(rules = Rules(features = Rules().features + "Shift"))
        .put(item).putClient(customer).startShift("Kasir", 100000)
    private val day = now().take(10)

    @Test fun savedChangeAndSplitPayment() {
        val cart = base.selectClient(customer).add(item)
        val first = cart.pay(cart.draft.id, "Cash", 100000, "Kasir", saveChange = 40000)
        assertEquals(40000L, first.walletBalance(customer.id))
        assertEquals(2000L, first.history.single().cashChange)
        assertEquals(198000L, first.expected(first.activeShift!!))
        assertEquals(58000L, report(first,day,day).getValue("Ringkasan")[4][1])
        assertEquals(98000L, report(first,day,day).getValue("Pembayaran")[0][1])
        val second = first.selectClient(customer).add(item)
        val sold = second.pay(second.draft.id, "QRIS", 18000, "Kasir", saldo = 40000)
        assertEquals(0L, sold.walletBalance(customer.id))
        assertEquals(198000L, sold.expected(sold.activeShift!!))
        val report = report(sold, day, day)
        assertEquals(116000L, report.getValue("Ringkasan")[4][1])
        assertEquals(98000L, report.getValue("Pembayaran")[0][1])
        assertEquals(18000L, report.getValue("Pembayaran")[1][1])
        val refunded = sold.refund(second.draft.id, "Uji", emptySet())
        assertEquals(40000L, refunded.walletBalance(customer.id))
        assertEquals(198000L, refunded.expected(refunded.activeShift!!))
        refunded.validate()
        assertEquals(refunded, restore(backup(refunded,"testwallet"),"testwallet").store)
    }

    @Test fun depositWithdrawAndDuplicate() {
        val deposited = base.moveWallet(customer.id, 58000, "Kasir", false, "deposit")
        assertEquals(158000L, deposited.expected(deposited.activeShift!!))
        assertThrows(IllegalArgumentException::class.java) { deposited.moveWallet(customer.id, 58000, "Kasir", false,"deposit") }
        assertThrows(IllegalArgumentException::class.java) { deposited.moveWallet(customer.id, -1000, "Kasir", false,"withdraw") }
        assertThrows(IllegalArgumentException::class.java) { deposited.moveWallet(customer.id, -60000, "Owner", true,"withdraw") }
        val cart = deposited.selectClient(customer).add(item)
        val paid = cart.pay(cart.draft.id, "Saldo", 0, saldo=58000)
        assertEquals(0L, paid.walletBalance(customer.id))
        assertThrows(IllegalArgumentException::class.java) { paid.pay(cart.draft.id, "Saldo",0, saldo=58000) }
        val refund = paid.refund(cart.draft.id,"Uji",emptySet())
        val end = refund.moveWallet(customer.id, -58000,"Owner",true,"withdraw")
        assertEquals(0L,end.walletBalance(customer.id))
        assertEquals(100000L,end.expected(end.activeShift!!))
        end.validate()
    }

    @Test fun mixedCashAndRefundPreserveChangeDeposit() {
        val funded = base.moveWallet(customer.id, 20000, "Kasir", false, "top-up")
        val cart = funded.selectClient(customer).add(item)
        val paid = cart.pay(cart.draft.id, "Cash", 50000, "Kasir", saldo = 20000, saveChange = 10000)
        assertEquals(2000L, paid.history.single().cashChange)
        assertEquals(10000L, paid.walletBalance(customer.id))
        assertEquals(168000L, paid.expected(paid.activeShift!!))
        val reversed = paid.refund(cart.draft.id, "Uji", emptySet())
        assertEquals(30000L, reversed.walletBalance(customer.id))
        assertEquals(130000L, reversed.expected(reversed.activeShift!!))
        assertEquals(0L, report(reversed, day, day).getValue("Ringkasan")[4][1])
        assertEquals(30000L, report(reversed, day, day).getValue("Pembayaran")[0][1])
        reversed.validate()
    }

    @Test fun invalidWalletCheckoutLeavesStoreUntouched() {
        val cart = base.selectClient(customer).add(item)
        assertThrows(IllegalArgumentException::class.java) { cart.pay(cart.draft.id,"Cash",100000,saveChange=42001) }
        assertThrows(IllegalArgumentException::class.java) { cart.pay(cart.draft.id,"Cash",57000,saldo=1000) }
        val guest = base.add(item)
        assertThrows(IllegalArgumentException::class.java) { guest.pay(guest.draft.id,"Cash",100000,saveChange=1000) }
        assertTrue(base.wallet.isEmpty())
    }
}
