package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.unit.*

@Composable
fun ColumnScope.Cart(s: Store, vm: Register, pay: () -> Unit) {
    val b = s.draft
    var confirm by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(false) }
    var name by rememberSaveable(b.id, b.client) { mutableStateOf(b.customer) }
    LazyColumn(Modifier.weight(1f), verticalArrangement = gap) {
        item {
            if (s.has("Pelanggan")) ClientButton(s, vm)
            if (b.client.isEmpty())
                Field("Nama pelanggan", name) { text ->
                    name = text
                    vm.edit { it.copy(draft = it.draft.copy(customer = text)) }
                }
            if (s.has("Takeaway"))
                Options(listOf("Dine In", "Takeaway"), if (b.takeaway) "Takeaway" else "Dine In") {
                    mode ->
                    vm.edit { it.switchType(mode=="Takeaway") }
                }
            if (!b.takeaway) TablePicker(s, vm)
            else s.open.find { it.id == b.id && it.table.isNotEmpty() }?.let {
                Text("Meja ${it.table} tetap terisi. Setelah menyimpan atau membayar, pilih Selesai Meja saat tamu pergi.", color = muted)
            }
        }
        if (b.lines.isEmpty())
            item {
                Text(
                    "Pilih produk untuk memulai pesanan.",
                    Modifier.padding(vertical = 16.dp),
                    color = muted,
                )
            }
        itemsIndexed(b.lines) { i, line ->
            HorizontalDivider()
            PairRow(line.name, money(line.amount))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(money(line.unitPrice), Modifier.weight(1f), color = muted)
                for (delta in listOf(-1, 1)) {
                    TextButton(
                        {
                            vm.edit { current ->
                                require(current.draft.lines.getOrNull(i)?.id == line.id)
                                current.quantity(i, delta)
                            }
                        },
                        Modifier.width(52.dp),
                    ) {
                        Text(if (delta < 0) "−" else "+", fontSize = 20.sp)
                    }
                    if (delta < 0) Text(line.qty.toString())
                }
            }
        }
        item {
            if (b.lines.isNotEmpty()) {
                if (s.has("Diskon")) Discount(s, vm)
                if (b.fixed > b.fixedLimit || (!s.has("Diskon") && (b.fixed > 0 || b.rate > 0)))
                    TextButton({ vm.edit { it.copy(draft = it.draft.copy(fixed = 0, rate = 0, used = 0)) } }) {
                        Text("Hapus diskon lama")
                    }
                if (b.total != b.subtotal || b.tax > 0 || b.serviceFee > 0)
                    b.breakdown().forEach { PairRow(it.first, money(it.second)) }
            }
            TextButton({ notes = true }) { Text(b.note.ifBlank { "+ Tambah catatan" }) }
            if (!b.emptyCart())
                TextButton({ confirm = true }) {
                    Text(
                        if (s.open.any { it.id == b.id }) "Tutup tanpa menyimpan perubahan"
                        else "Kosongkan"
                    )
                }
        }
    }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Total", Modifier.weight(1f))
        Title(money(b.total), 24)
    }
    Row(horizontalArrangement = gap) {
        if (s.has("Open Bill"))
            OutlinedButton(
                { vm.edit { it.saveBill() } },
                Modifier.weight(1f).heightIn(min = 52.dp),
                enabled = b.lines.isNotEmpty(),
                shape = round,
            ) {
                Text("Simpan Bill")
            }
        Box(Modifier.weight(1f)) {
            Action(
                if (s.has("Shift") && s.activeShift == null) "Buka shift" else "Bayar",
                b.lines.isNotEmpty(),
                {
                    try {
                        s.checkOrder()
                        pay()
                    } catch (e: IllegalArgumentException) {
                        vm.message = e.message ?: "Periksa pesanan"
                    }
                },
            )
        }
    }
    if (confirm)
        Popup("Buang perubahan di keranjang?", { confirm = false }) {
            Action("Buang perubahan") {
                vm.edit { it.copy(draft = Bill()) }
                confirm = false
            }
        }
    if (notes)
        Popup("Catatan pesanan", { notes = false }) {
            var text by remember { mutableStateOf(b.note) }
            Field("Catatan", text) { text = it }
            Action("Simpan") {
                vm.edit { it.copy(draft = it.draft.copy(note = text)) }
                notes = false
            }
        }
}

@Composable
fun Payment(s: Store, vm: Register, mode: String, select: (String) -> Unit) {
    val b = s.draft
    var amount by rememberSaveable { mutableStateOf("") }
    val cash = amount.toLongOrNull() ?: 0L
    var saldoText by rememberSaveable(b.id) { mutableStateOf("") }
    var saveText by rememberSaveable(b.id, mode, cash) { mutableStateOf("") }
    val balance = if (s.has("Saldo titipan") && s.has("Pelanggan") && b.client.isNotBlank()) s.walletBalance(b.client) else 0L
    val saldo = saldoText.toLongOrNull() ?: 0L
    val due = b.total - saldo
    val saved = saveText.toLongOrNull() ?: 0L
    var verified by remember(b.id,mode,due){mutableStateOf(false)}
    val validSaldo = saldo in 0..minOf(balance, b.total)
    Popup(mode, { select("") }) {
        if (b.table.isNotEmpty()) Text(b.atTable())
        Title(money(b.total), 28)
        if (mode == "Pilih metode") {
            if (balance > 0L) {
                PairRow("Saldo tersedia", money(balance))
                Field("Gunakan saldo (opsional)", saldoText, true) { saldoText = it }
                TextButton({ saldoText = minOf(balance,b.total).toString() }) { Text("Gunakan saldo maksimal") }
                if (!validSaldo) Text("Saldo melebihi tagihan atau saldo tersedia", color = MaterialTheme.colorScheme.error)
                else if (saldo > 0L) PairRow("Sisa bayar", money(due))
            }
            if (validSaldo && saldo > 0L && due == 0L) Action("Bayar dengan saldo") { select("Saldo") }
            Row(horizontalArrangement = gap) {
                listOf("Cash", "QRIS")
                    .filter { it == "Cash" || s.has("QRIS") }
                    .forEach { method ->
                        OutlinedButton(
                            { select(method) },
                            Modifier.weight(1f).heightIn(min = 76.dp),
                            enabled = validSaldo && (saldo == 0L || due > 0L),
                            shape = round,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Title(method, 18)
                                Text(
                                    if (method == "Cash") s.rules.cashLabel else s.rules.qrLabel,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
            }
            if (s.has("Kasbon"))
                TextButton(
                    { select("Kasbon") },
                    enabled = saldo == 0L && b.client.isNotBlank() && b.used == 0L && b.total > 0,
                ) {
                    Text(
                        if (b.client.isBlank()) "Pilih pelanggan untuk kasbon"
                        else if (b.used > 0) "Lepas poin untuk kasbon" else "Kasbon / DP tunai"
                    )
                }
        } else {
            if (saldo > 0L) {
                PairRow("Dari saldo", money(saldo))
                PairRow("Sisa bayar", money(due))
            }
            if (mode == "Kasbon") {
                Field("Uang muka tunai (opsional)", amount, true) { amount = it }
                if (cash >= b.total)
                    Text(
                        "DP harus kurang dari total. Untuk pelunasan, pilih Cash.",
                        color = MaterialTheme.colorScheme.error,
                    )
                else PairRow("Sisa piutang", money(b.total - cash))
            } else if (mode == "Cash") {
                PairRow("Uang diterima", money(cash))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton({ amount = due.toString() }) { Text("Uang Pas") }
                    suggestions(due).forEach { n ->
                        TextButton({ amount = n.toString() }) { Text(money(n)) }
                    }
                }
                (listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "000", "0", "⌫"))
                    .chunked(3)
                    .forEach { keys ->
                        Row(horizontalArrangement = gap) {
                            keys.forEach { key ->
                                OutlinedButton(
                                    {
                                        if (key == "⌫") amount = amount.dropLast(1)
                                        else if (amount.length + key.length <= 13)
                                            amount = (amount + key).trimStart('0')
                                    },
                                    Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = round,
                                    contentPadding = PaddingValues(3.dp),
                                ) {
                                    Text(key, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                PairRow(
                    if (cash >= due) "Kembalian" else "Kurang",
                    money(kotlin.math.abs(cash - due)),
                )
                if (cash > due && b.client.isNotBlank() && s.has("Pelanggan") && s.has("Saldo titipan")) {
                    Field("Titip kembalian (opsional)", saveText, true) { saveText = it }
                    TextButton({ saveText = (cash - due).toString() }) { Text("Titip semua kembalian") }
                    if (saved in 0..(cash-due)) PairRow("Kembali tunai", money(cash-due-saved))
                    else Text("Titipan melebihi kembalian", color = MaterialTheme.colorScheme.error)
                }
            } else if (mode == "QRIS") {
                Text("Periksa pembayaran di aplikasi merchant.")
                Toggle("Dana ${money(due)} sudah masuk",verified){verified=it}
            }
            else Text("Tagihan dibayar dari saldo titipan pelanggan.")
            var ownerPin by remember(b, mode) { mutableStateOf("") }
            var reason by remember(b, mode) { mutableStateOf("") }
            if (b.manualFreeSale) {
                if (s.staff.none { it.enabled && it.role == "Owner" })
                    Text("Daftarkan Owner di Pegawai untuk menyetujui diskon penuh.")
                else Text("Diskon penuh memerlukan persetujuan Owner.")
                Field("Alasan diskon penuh", reason) { reason = it }
                Field("PIN Owner", ownerPin, numeric = true, secret = true) { ownerPin = it }
            }
            Action(
                if (mode == "Cash") "Selesaikan Pembayaran" else "Transaksi Selesai",
                validSaldo && (!b.manualFreeSale || (reason.isNotBlank() && ownerPin.length >= 6)) && when (mode) {
                    "Saldo" -> due == 0L && saldo > 0L
                    "QRIS" -> verified && (due > 0L || saldo == 0L)
                    "Kasbon" -> saldo == 0L && cash < b.total
                    else -> cash >= due && saved in 0..(cash-due)
                },
            ) {
                vm.edit({
                    vm.receipt = vm.data!!.history.first()
                    select("")
                }) {
                    require(it.draft == b) { "Pesanan berubah, periksa ulang" }
                    it.pay(
                        b.id,
                        mode,
                        when (mode) {
                            "QRIS" -> due
                            "Saldo" -> 0L
                            else -> cash
                        },
                        vm.actor,
                        saldo,
                        if (mode == "Cash") saved else 0L,
                        ownerPin,
                        reason,
                    )
                        .log(vm.actor, "$mode #${b.number}")
                }
            }
            TextButton({
                select("Pilih metode")
                amount = ""
            }) {
                Text("Ganti metode pembayaran")
            }
        }
    }
}

@Composable
fun Detail(b: Bill) {
    if (b.queue > 0) Title("Antrean ${b.ticket}", 18)
    Text("#${b.number}  ${b.atTable()}  •  " + if (b.takeaway) "Takeaway" else "Dine In")
    Text(b.paid.ifEmpty { b.opened })
    b.lines.forEach { line ->
        PairRow("${line.qty} × ${line.name}", money(line.amount))
        if (line.parts.first().id != line.id)
            Text(line.parts.joinToString { "${it.qty} × ${it.name}" }, color = muted)
    }
    if (b.note.isNotEmpty()) Text(b.note)
    if (b.staff != "") Text("Kasir · ${b.staff}")
    if (b.total != b.subtotal || b.tax > 0 || b.serviceFee > 0)
        b.breakdown().forEach { PairRow(it.first, money(it.second)) }
    if (b.method == "Kasbon") {
        b.collections.forEach { PairRow("${it.time} · ${it.method}", money(it.amount)) }
        PairRow("Sisa tagihan", money(b.balance))
    }
    PairRow("Total ${b.method}", money(b.total))
    if (b.saldoUsed > 0L) {
        PairRow("Dari saldo titipan", money(b.saldoUsed))
        if (b.method != "Saldo") PairRow("Dari ${b.method}", money(b.total - b.saldoUsed))
    }
    if (b.method == "Cash") {
        PairRow("Uang diterima", money(b.received))
        PairRow("Kembalian tunai", money(b.cashChange))
        if (b.changeSaved > 0L) PairRow("Dititipkan", money(b.changeSaved))
    }
    if (b.reason.isNotEmpty()) Text("${b.reversed} · ${b.reason}")
}

@Composable
fun Orders(s: Store, vm: Register, open: Boolean, resume: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Semua") }
    var date by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<Bill?>(null) }
    val orders =
        (if (open) s.open else s.history).filter {
            (it.number.contains(query, true) ||
                it.ticket.contains(query, true) ||
                it.atTable().contains(query, true)) &&
                (method == "Semua" || it.method == method) &&
                it.paid.ifBlank { it.reversed }.startsWith(date)
        }
    LazyColumn(verticalArrangement = gap) {
        item {
            Field("Cari nama, nomor atau meja", query) { query = it }
            if (!open) {
                Field("Tanggal YYYY-MM-DD", date) { date = it }
                Options(listOf("Semua", "Cash", "QRIS", "Kasbon", "Saldo"), method) { method = it }
            }
        }
        if (orders.isEmpty()) item { Text("Belum ada transaksi yang cocok") }
        items(orders) { b ->
            Column(Modifier.fillMaxWidth().clickable { detail = b }.padding(vertical = 9.dp)) {
                PairRow("${b.ticket}  ${b.atTable()}", money(b.total))
                val status =
                    when {
                        open -> "${b.lines.sumOf { it.qty }} item · ${b.stage}"
                        b.paid.isBlank() -> "Dibatalkan"
                        b.reason.isNotBlank() -> "Refund"
                        b.balance > 0 -> "Kasbon · Sisa ${money(b.balance)}"
                        b.method == "Kasbon" -> "Kasbon · Lunas"
                        else -> b.method
                    }
                Text("${b.paid.ifBlank { b.opened }}  ·  $status", color = muted)
            }
            HorizontalDivider()
        }
    }
    detail?.let { b ->
        var reverse by remember { mutableStateOf(false) }
        Popup(if (open) "Open Bill" else "Riwayat transaksi", { detail = null }) {
            Detail(b)
            if (open)
                Action("Lanjutkan pesanan") {
                    vm.edit({
                        detail = null
                        resume()
                    }) { current ->
                        val d = current.draft
                        require(
                            d.id == b.id ||
                                d.emptyCart()
                        ) {
                            "Simpan atau kosongkan keranjang dahulu"
                        }
                        current.copy(draft = if (d.id == b.id) d else b)
                    }
                }
            else if (b.paid.isNotBlank()) PrintButton(vm, s.receiptShop(), b)
            if (s.has("Dapur") && b.reversed.isEmpty()) PrintButton(vm, s.receiptShop(), s.location(b), true)
            if (b.reversed.isEmpty() && vm.manager) {
                val label = if (open) "Batalkan bill" else "Refund penuh"
                if (!reverse) TextButton({ reverse = true }) { Text(label) }
                else {
                    var reason by remember { mutableStateOf("") }
                    var returned by remember { mutableStateOf(setOf<String>()) }
                    Field("Alasan", reason) { reason = it }
                    val shortage = if (open) 0L else s.refundPointShortage(b)
                    if (shortage > 0) {
                        Text("Refund tertunda. Kurang $shortage poin. Lepas poin di Open Bill atau periksa transaksi penukaran sebelum mengembalikan dana.", color = MaterialTheme.colorScheme.error)
                    } else if (!open) {
                        Text("Kembalikan dana Cash/QRIS secara terpisah. Pilih barang yang kembali ke stok.")
                        if (b.saldoUsed > 0) PairRow("Otomatis kembali ke saldo", money(b.saldoUsed))
                        b.collections.filter { it.method != "Saldo" }.groupBy { it.method }.forEach { (method, payments) ->
                            PairRow("Kembalikan $method", money(payments.sumOf { it.amount }))
                        }
                        if (b.changeSaved > 0) Text("Titipan kembalian tetap tersimpan sebagai saldo pelanggan.")
                        b.needs.forEach { (id, q) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    id in returned,
                                    { returned = if (it) returned + id else returned - id },
                                )
                                Text("$q × ${s.item(id).name}")
                            }
                        }
                    }
                    Action(
                        "Konfirmasi · ${money(if(b.method=="Kasbon")b.total-b.balance else b.total)}",
                        reason.isNotBlank() && shortage == 0L,
                    ) {
                        vm.edit({ detail = null }) {
                            (if (open) it.cancel(b.id, reason)
                                else it.refund(b.id, reason, returned, vm.actor))
                                .log(vm.actor, "$label #${b.number} · $reason")
                        }
                    }
                }
            }
        }
    }
}
