package id.ombra.pos

import kotlinx.serialization.Serializable

@Serializable
data class WalletEntry(
    val client: String,
    val amount: Long,
    val cashDelta: Long,
    val reason: String,
    val time: String = now(),
    val shift: String = "",
    val staff: String = "",
    val bill: String = "",
    val id: String = uid(),
)

fun Store.walletBalance(client: String) = wallet.filter { it.client == client }.sumOf { it.amount }

fun Store.checkWallet(client: String) {
    require(has("Pelanggan") && has("Saldo titipan")) { "Aktifkan saldo titipan di Pengaturan" }
    require(customers.any { it.id == client }) { "Pilih pelanggan terdaftar" }
}

fun Store.moveWallet(client: String, amount: Long, who: String, manager: Boolean, request: String): Store {
    checkWallet(client)
    require(amount in -999999999999L..999999999999L && amount != 0L) { "Periksa nominal" }
    require(amount > 0 || manager) { "Penarikan membutuhkan Owner atau Supervisor" }
    require(walletBalance(client) + amount >= 0L) { "Saldo tidak cukup" }
    require(request.isNotBlank() && wallet.none { it.id == request }) { "Mutasi sudah dicatat" }
    val reason = if (amount > 0) "Setor tunai" else "Tarik tunai"
    return copy(wallet = wallet + WalletEntry(client, amount, amount, reason, shift = shiftId(), staff = who, id = request))
        .log(who, "$reason ${money(kotlin.math.abs(amount))}")
}

fun Store.validateWallet() {
    require(wallet.map { it.id }.distinct().size == wallet.size)
    val balances = mutableMapOf<String, Long>()
    val clients = customers.map { it.id }.toSet()
    val bills = history.associateBy { it.id }
    val byBill = wallet.filter { it.bill.isNotBlank() }.groupBy { it.bill }
    wallet.forEach { e ->
        require(e.client in clients && e.amount in -999999999999L..999999999999L && e.amount != 0L)
        require(when(e.reason) {
            "Setor tunai" -> e.amount > 0 && e.cashDelta == e.amount && e.bill.isBlank()
            "Tarik tunai" -> e.amount < 0 && e.cashDelta == e.amount && e.bill.isBlank()
            "Titip kembalian" -> e.amount > 0 && e.cashDelta == e.amount && e.bill.isNotBlank()
            "Bayar pesanan" -> e.amount < 0 && e.cashDelta == 0L && e.bill.isNotBlank()
            "Refund saldo" -> e.amount > 0 && e.cashDelta == 0L && e.bill.isNotBlank()
            else -> false
        })
        val next = Math.addExact(balances[e.client] ?: 0L, e.amount)
        require(next >= 0L)
        balances[e.client] = next
        if (e.bill.isNotBlank()) require(bills[e.bill]?.client == e.client)
    }
    history.forEach { b ->
        val events = byBill[b.id].orEmpty()
        require(events.filter { it.reason == "Bayar pesanan" }.sumOf { it.amount } == -b.saldoUsed)
        require(events.filter { it.reason == "Titip kembalian" }.sumOf { it.amount } == b.changeSaved)
        require(events.filter { it.reason == "Refund saldo" }.sumOf { it.amount } == if (b.reversed.isEmpty()) 0L else b.saldoUsed)
    }
}
