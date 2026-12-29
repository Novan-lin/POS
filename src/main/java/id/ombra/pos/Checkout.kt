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
    var name by rememberSaveable(b.id) { mutableStateOf(b.customer) }
    LazyColumn(Modifier.weight(1f), verticalArrangement = gap) {
        item {
            Field("Nama pelanggan", name) { text ->
                name = text
                vm.edit { it.copy(draft = it.draft.copy(customer = text)) }
            }
            Options(listOf("Dine In", "Takeaway"), if (b.takeaway) "Takeaway" else "Dine In") { mode
                ->
                vm.edit { it.copy(draft = it.draft.copy(takeaway = mode == "Takeaway")) }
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
                Text(money(line.price), Modifier.weight(1f), color = muted)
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
            TextButton({ notes = true }) { Text(b.note.ifBlank { "+ Tambah catatan" }) }
            if (b.lines.isNotEmpty() || b.customer.isNotEmpty() || b.note.isNotEmpty())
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
        OutlinedButton(
            { vm.edit { it.saveBill() } },
            Modifier.weight(1f).heightIn(min = 52.dp),
            enabled = b.lines.isNotEmpty(),
            shape = round,
        ) {
            Text("Simpan Bill")
        }
        Box(Modifier.weight(1f)) { Action("Bayar", b.lines.isNotEmpty(), pay) }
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
    Popup(mode, { select("") }) {
        Title(money(b.total), 28)
        if (mode == "Pilih metode") {
            Row(horizontalArrangement = gap) {
                listOf("Cash", "QRIS").forEach { method ->
                    OutlinedButton(
                        { select(method) },
                        Modifier.weight(1f).heightIn(min = 76.dp),
                        shape = round,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Title(method, 18)
                            Text(if (method == "Cash") "Tunai" else "QR statis", fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            if (mode == "Cash") {
                PairRow("Uang diterima", money(cash))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    TextButton({ amount = b.total.toString() }) { Text("Uang Pas") }
                    suggestions(b.total).forEach { n ->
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
                    if (cash >= b.total) "Kembalian" else "Kurang",
                    money(kotlin.math.abs(cash - b.total)),
                )
            } else Text("Periksa pembayaran di aplikasi merchant.")
            Action(
                if (mode == "Cash") "Selesaikan Pembayaran" else "Transaksi Selesai",
                mode == "QRIS" || cash >= b.total,
            ) {
                vm.edit({
                    vm.receipt = vm.data!!.history.first()
                    select("")
                }) {
                    it.pay(b.id, mode, if (mode == "Cash") cash else b.total)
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
    Text("#${b.number}  ${b.customer}  •  " + if (b.takeaway) "Takeaway" else "Dine In")
    Text(b.paid.ifEmpty { b.opened })
    b.lines.forEach { line ->
        PairRow("${line.qty} × ${line.name}", money(line.amount))
        if (line.parts.first().id != line.id)
            Text(line.parts.joinToString { "${it.qty} × ${it.name}" }, color = muted)
    }
    if (b.note.isNotEmpty()) Text(b.note)
    PairRow("Total ${b.method}", money(b.total))
    if (b.method == "Cash") {
        PairRow("Uang diterima", money(b.received))
        PairRow("Kembalian", money(b.received - b.total))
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
            (it.number.contains(query, true) || it.customer.contains(query, true)) &&
                (method == "Semua" || it.method == method) &&
                it.paid.ifBlank { it.reversed }.startsWith(date)
        }
    LazyColumn(verticalArrangement = gap) {
        item {
            Field("Cari nama atau nomor", query) { query = it }
            if (!open) {
                Field("Tanggal YYYY-MM-DD", date) { date = it }
                Options(listOf("Semua", "Cash", "QRIS"), method) { method = it }
            }
        }
        if (orders.isEmpty()) item { Text("Belum ada transaksi yang cocok") }
        items(orders) { b ->
            Column(Modifier.fillMaxWidth().clickable { detail = b }.padding(vertical = 9.dp)) {
                PairRow("#${b.number}  ${b.customer}", money(b.total))
                val status =
                    when {
                        open -> "${b.lines.sumOf { it.qty }} item"
                        b.paid.isBlank() -> "Dibatalkan"
                        b.reason.isNotBlank() -> "Refund"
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
                                (d.lines.isEmpty() && d.customer.isEmpty() && d.note.isEmpty())
                        ) {
                            "Simpan atau kosongkan keranjang dahulu"
                        }
                        current.copy(draft = if (d.id == b.id) d else b)
                    }
                }
            else if (b.paid.isNotBlank()) PrintButton(vm, s.shop, b)
            if (b.reversed.isEmpty()) {
                val label = if (open) "Batalkan bill" else "Refund penuh"
                if (!reverse) TextButton({ reverse = true }) { Text(label) }
                else {
                    var reason by remember { mutableStateOf("") }
                    var returned by remember { mutableStateOf(setOf<String>()) }
                    Field("Alasan", reason) { reason = it }
                    if (!open) {
                        Text("Kembalikan dana secara terpisah. Pilih barang yang kembali ke stok.")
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
                    Action("Konfirmasi · ${money(b.total)}", reason.isNotBlank()) {
                        vm.edit({ detail = null }) {
                            if (open) it.cancel(b.id, reason) else it.refund(b.id, reason, returned)
                        }
                    }
                }
            }
        }
    }
}
