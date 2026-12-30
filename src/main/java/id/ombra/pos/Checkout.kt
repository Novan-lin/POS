package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

@Composable
fun ColumnScope.Cart(s: Store, vm: Register, pay: () -> Unit) {
    val b = s.draft
    val locked = b.splitPricing != null
    var splitting by remember(b.id) { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(false) }
    var edit by remember(b) { mutableStateOf<Int?>(null) }
    var undo by remember(b.id) { mutableStateOf<Pair<Bill, Bill>?>(null) }
    LazyColumn(Modifier.weight(1f), verticalArrangement = gap) {
        item {
            if (locked) Text("Tagihan hasil split. Item, pelanggan dan diskon terkunci agar total tetap sama.", color = muted)
            if (!locked && s.has("Takeaway"))
                Options(listOf("Dine In", "Takeaway"), if (b.takeaway) "Takeaway" else "Dine In") {
                    mode ->
                    vm.edit { it.switchType(mode == "Takeaway") }
                }
            if (!b.takeaway) TablePicker(s, vm)
            else
                s.open
                    .find { it.id == b.id && it.table.isNotEmpty() }
                    ?.let {
                        Text(
                            "Meja ${it.table} tetap terisi. Setelah menyimpan atau membayar, pilih Selesai Meja saat tamu pergi.",
                            color = muted,
                        )
                    }
            if (locked) {
                if (b.customer.isNotBlank()) PairRow("Pelanggan", b.customer)
            } else if (s.has("Pelanggan")) ClientButton(s, vm)
            else
                Field("Nama pelanggan (opsional)", b.customer) { text ->
                    vm.edit { it.copy(draft = it.draft.copy(customer = text)) }
                }
        }
        if (b.lines.isEmpty())
            item {
                Icon(Icons.Default.ShoppingCart, null, Modifier.padding(top = 20.dp), tint = muted)
                Text(
                    "Pilih produk untuk memulai pesanan.",
                    Modifier.padding(vertical = 16.dp),
                    color = muted,
                )
            }
        itemsIndexed(b.lines) { i, line ->
            HorizontalDivider()
            Row(
                Modifier.fillMaxWidth().clickable(enabled = !locked) { edit = i }.heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(line.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        line.displayOption.ifBlank { "Varian / catatan" },
                        color = green,
                        fontSize = 13.sp,
                    )
                }
                Text(money(line.amount), fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(money(line.unitPrice), Modifier.weight(1f), color = muted)
                for (delta in listOf(-1, 1)) {
                    TextButton(
                        {
                            val removing = delta < 0 && line.qty == 1
                            vm.edit({ if (removing) undo = b to vm.data!!.draft }) { current ->
                                require(
                                    current.draft.id == b.id &&
                                        current.draft.lines.getOrNull(i)?.id == line.id
                                )
                                if (removing || (delta < 0 && current.draft.lines[i].qty == 1))
                                    require(current.draft == b) {
                                        "Pesanan berubah. Periksa jumlah."
                                    }
                                current.quantity(i, delta)
                            }
                        },
                        Modifier.width(52.dp),
                        enabled = !locked,
                    ) {
                        if (delta < 0 && line.qty == 1)
                            Icon(
                                Icons.Default.Delete,
                                "Hapus ${line.name}",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        else Text(if (delta < 0) "−" else "+", fontSize = 20.sp)
                    }
                    if (delta < 0) Text(line.qty.toString())
                }
            }
        }
        item {
            if (b.lines.isNotEmpty()) {
                if (!locked && s.has("Diskon")) Discount(s, vm)
                if (!locked && (b.fixed > b.fixedLimit || (!s.has("Diskon") && (b.fixed > 0 || b.rate > 0))))
                    TextButton({
                        vm.edit { it.copy(draft = it.draft.copy(fixed = 0, rate = 0, used = 0)) }
                    }) {
                        Text("Hapus diskon lama")
                    }
                if (b.total != b.subtotal || b.tax > 0 || b.serviceFee > 0)
                    b.breakdown().forEach { PairRow(it.first, money(it.second)) }
            }
            if (s.has("Open Bill") && b.lines.sumOf { it.qty } > 1)
                TextButton({ splitting = true }) { Text("Pisah tagihan") }
            TextButton({ notes = true }) { Text(b.note.ifBlank { "+ Tambah catatan" }) }
            if (!b.emptyCart())
                TextButton({ confirm = true }) {
                    Text(
                        if (s.open.any { it.id == b.id }) "Tutup tanpa menyimpan perubahan"
                        else "Kosongkan keranjang"
                    )
                }
        }
    }
    undo?.let { (before, after) ->
        if (!locked && after == b)
            TextButton({
                vm.edit({ undo = null }) {
                    it.undoDraftRemoval(after, before)
                }
            }) {
                Text("Urungkan hapus produk")
            }
    }
    if (splitting) SplitBillPicker(b, { splitting = false }) { counts ->
        vm.edit({ splitting = false; vm.message = "Tagihan dipisah. Bayar bagian pertama; bagian lain di Open Bill." }) {
            it.splitDraft(b, counts, vm.actor)
        }
    }
    edit?.let { index ->
        val line = b.lines[index]
        val product = s.item(line.id)
        if (product.modifierGroups.isNotEmpty() || line.modifiers.isNotEmpty()) {
            ModifierPicker(s, product, line, { edit = null }) { selected, note ->
                vm.edit({ edit = null }) { it.configureLine(b, index, selected, note) }
            }
        } else {
            var option by remember(line) { mutableStateOf(line.option) }
            Popup(line.name, { edit = null }) {
                Text("Untuk seluruh ${line.qty} item di baris ini. Harga tetap.", color = muted)
                Options(listOf("Panas", "Es", "Tanpa es"), option) { option = it }
                Field("Varian atau catatan", option) { option = it }
                Action("Simpan") { vm.edit({ edit = null }) { it.updateOption(b, index, option) } }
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
                Text("Simpan pesanan")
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
            TextButton({ confirm = false }) { Text("Batal") }
            Button(
                onClick = {
                    vm.edit { it.copy(draft = Bill()) }
                    confirm = false
                },
                colors =
                    ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
                shape = round,
            ) {
                Text("Buang perubahan")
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
fun SplitBillPicker(b: Bill, dismiss: () -> Unit, save: (Map<Int, Int>) -> Unit) {
    var counts by remember(b) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    val preview = runCatching { b.splitParts(counts) }
    Popup("Pisah tagihan", dismiss) {
        Text("Pilih jumlah tiap item untuk tagihan pertama. Sisanya disimpan di Open Bill. Diskon, pajak, layanan dan harga grosir dialokasikan tanpa mengubah total.")
        b.lines.forEachIndexed { index, line ->
            val qty = counts[index] ?: 0
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(line.name)
                    if (line.displayOption.isNotBlank()) Text(line.displayOption, color = muted)
                    Text("${line.qty} × ${money(line.unitPrice)}", color = muted)
                }
                TextButton({ counts = counts + (index to qty - 1) }, enabled = qty > 0) { Text("−") }
                Text(qty.toString())
                TextButton({ counts = counts + (index to qty + 1) }, enabled = qty < line.qty) { Text("+") }
            }
            HorizontalDivider()
        }
        preview.getOrNull()?.let { (first, second) ->
            PairRow("Tagihan pertama", money(first.total))
            PairRow("Tagihan kedua", money(second.total))
            PairRow("Total tetap", money(b.total))
        } ?: Text(preview.exceptionOrNull()?.message.orEmpty(), color = muted)
        Action("Simpan dua tagihan", preview.isSuccess) { save(counts) }
    }
}

@Composable
fun Payment(s: Store, vm: Register, mode: String, select: (String) -> Unit) {
    val b = s.draft
    var amount by rememberSaveable { mutableStateOf("") }
    val cash = amount.toLongOrNull() ?: 0L
    var saldoText by rememberSaveable(b.id) { mutableStateOf("") }
    var qrText by rememberSaveable(b.id, mode) { mutableStateOf("") }
    val mixed = mode == "Kombinasi"
    val cashMethod = mode == "Cash" || mixed
    val qris = if (mixed) qrText.toLongOrNull() ?: 0L else 0L
    var saveText by rememberSaveable(b.id, mode, cash, qris) { mutableStateOf("") }
    val balance =
        if (s.has("Saldo titipan") && s.has("Pelanggan") && b.client.isNotBlank())
            s.walletBalance(b.client)
        else 0L
    val saldo = saldoText.toLongOrNull() ?: 0L
    val due = b.total - saldo
    val validQr = !mixed || qris in 1 until due
    val cashDue = if (validQr) due - qris else due
    val saved = saveText.toLongOrNull() ?: 0L
    var verified by remember(b.id, mode, due, qris) { mutableStateOf(false) }
    val validSaldo = saldo in 0..minOf(balance, b.total)
    var ownerPin by remember(b, mode) { mutableStateOf("") }
    var reason by remember(b, mode) { mutableStateOf("") }
    var chooseClient by remember { mutableStateOf(false) }
    if (chooseClient) {
        ClientButton(s, vm, true) { chooseClient = false }
        return
    }
    val choosing = mode == "Pilih metode"
    val heading =
        when (mode) {
            "Cash" -> "Pembayaran tunai"
            "Kombinasi" -> "Tunai + QRIS"
            "Pilih metode" -> "Metode pembayaran"
            else -> mode
        }
    val footer: (@Composable ColumnScope.() -> Unit)? =
        if (choosing) null
        else
            ({
                if (cashMethod) {
                    val short = cash < cashDue
                    val change = if (short) cashDue - cash else (cash - cashDue - saved).coerceAtLeast(0L)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (short) "Kurang"
                            else if (saved > 0) "Kembalian tunai" else "Kembalian",
                            Modifier.weight(1f),
                            color = if (short) MaterialTheme.colorScheme.error else forest,
                        )
                        Title(money(change), 26)
                    }
                }
                Action(
                    if (vm.paying) "Memproses…"
                    else if (mode == "Kasbon") "Simpan kasbon" else "Selesaikan pembayaran",
                    !vm.paying &&
                        validSaldo &&
                        (!b.manualFreeSale || (reason.isNotBlank() && ownerPin.length >= 6)) &&
                        when (mode) {
                            "Saldo" -> due == 0L && saldo > 0L
                            "QRIS" -> verified && (due > 0L || saldo == 0L)
                            "Kasbon" -> saldo == 0L && cash < b.total
                            "Kombinasi" -> validQr && verified && cash >= cashDue && saved in 0..(cash - cashDue)
                            else -> cash >= cashDue && saved in 0..(cash - cashDue)
                        },
                ) {
                    vm.submitPayment({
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
                                if (cashMethod) saved else 0L,
                                ownerPin,
                                reason,
                                qris = qris,
                            )
                            .log(vm.actor, "$mode #${b.number}")
                    }
                }
            })
    key(mode) {
        Popup(
            heading,
            { if (!vm.paying) select("") },
            footer,
            headerAction = {
                if (!choosing)
                    TextButton(
                        {
                            select("Pilih metode")
                            amount = ""
                            qrText = ""
                        },
                        enabled = !vm.paying,
                    ) {
                        Text("Ganti metode")
                    }
            },
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (b.table.isNotEmpty()) b.atTable() else "Total tagihan",
                    Modifier.weight(1f),
                    color = muted,
                )
                Title(money(b.total), 28)
            }
            if (mode == "Pilih metode") {
                if (balance > 0L) {
                    PairRow("Saldo tersedia", money(balance))
                    Field("Gunakan saldo (opsional)", saldoText, rupiah = true) { saldoText = it }
                    TextButton({ saldoText = minOf(balance, b.total).toString() }) {
                        Text("Gunakan saldo maksimal")
                    }
                    if (!validSaldo)
                        Text(
                            "Saldo melebihi tagihan atau saldo tersedia",
                            color = MaterialTheme.colorScheme.error,
                        )
                    else if (saldo > 0L) PairRow("Sisa bayar", money(due))
                }
                if (validSaldo && saldo > 0L && due == 0L)
                    Action("Bayar dengan saldo") { select("Saldo") }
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
                                    Title(if (method == "Cash") "Tunai" else method, 18)
                                    val label =
                                        if (method == "Cash") s.rules.cashLabel else s.rules.qrLabel
                                    if (label.isNotBlank() && label != "Tunai" && label != "QRIS")
                                        Text(label, fontSize = 13.sp)
                                }
                            }
                        }
                }
                if (s.has("QRIS"))
                    OutlinedButton(
                        { select("Kombinasi") },
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        enabled = validSaldo && due > 1L,
                        shape = round,
                    ) { Text("Tunai + QRIS") }
                if (s.has("Kasbon"))
                    TextButton(
                        { if (b.client.isBlank()) chooseClient = true else select("Kasbon") },
                        enabled = saldo == 0L && s.has("Pelanggan") && b.used == 0L && b.total > 0,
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
                    Field("Uang muka tunai (opsional)", amount, rupiah = true) { amount = it }
                    if (cash >= b.total)
                        Text(
                            "DP harus kurang dari total. Untuk pelunasan, pilih Tunai.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    else PairRow("Sisa piutang", money(b.total - cash))
                } else if (cashMethod) {
                    if (mixed) {
                        Field("Nominal QRIS", qrText, rupiah = true) { qrText = it }
                        if (!validQr) Text(
                            if (qrText.isBlank()) "Masukkan bagian pembayaran QRIS." else "QRIS harus lebih dari Rp0 dan kurang dari sisa tagihan.",
                            color = if (qrText.isBlank()) muted else MaterialTheme.colorScheme.error
                        ) else {
                            PairRow("Sisa tunai", money(cashDue))
                            Toggle("Dana QRIS ${money(qris)} sudah diterima", verified) { verified = it }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Uang diterima", Modifier.weight(1f))
                        Title(money(cash), 24)
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        TextButton({ amount = cashDue.toString() }) { Text("Uang pas") }
                        suggestions(cashDue).forEach { n ->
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
                                        Modifier.weight(1f)
                                            .heightIn(
                                                min =
                                                    if (
                                                        androidx.compose.ui.platform
                                                            .LocalConfiguration
                                                            .current
                                                            .screenHeightDp < 700
                                                    )
                                                        48.dp
                                                    else 56.dp
                                            ),
                                        shape = round,
                                        contentPadding = PaddingValues(3.dp),
                                    ) {
                                        Text(key, fontSize = 21.sp)
                                    }
                                }
                            }
                        }
                    if (
                        validQr && cash > cashDue &&
                            b.client.isNotBlank() &&
                            s.has("Pelanggan") &&
                            s.has("Saldo titipan")
                    ) {
                        Field("Titip kembalian (opsional)", saveText, rupiah = true) { saveText = it }
                        TextButton({ saveText = (cash - cashDue).toString() }) {
                            Text("Titip semua kembalian")
                        }
                        if (saved !in 0..(cash - cashDue))
                            Text(
                                "Titipan melebihi kembalian",
                                color = MaterialTheme.colorScheme.error,
                            )
                    }
                } else if (mode == "QRIS") {
                    Text("Periksa pembayaran di aplikasi merchant.")
                    Row(
                        Modifier.fillMaxWidth()
                            .toggleable(verified, role = Role.Checkbox) { verified = it }
                            .heightIn(min = 56.dp)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = gap,
                    ) {
                        Checkbox(verified, null)
                        Text("Saya sudah menerima ${money(due)}")
                    }
                } else Text("Tagihan dibayar dari saldo titipan pelanggan.")
                if (b.manualFreeSale) {
                    if (s.staff.none { it.enabled && it.role == "Owner" })
                        Text("Daftarkan Owner di Pegawai untuk menyetujui diskon penuh.")
                    else Text("Diskon penuh memerlukan persetujuan Owner.")
                    Field("Alasan diskon penuh", reason) { reason = it }
                    Field("PIN Owner", ownerPin, numeric = true, secret = true) { ownerPin = it }
                }
            }
        }
    }
}

@Composable
fun ReceiptSummary(s: Store, b: Bill, vm: Register) {
    var details by remember(b.id) { mutableStateOf(false) }
    var survey by remember(b.id) { mutableStateOf(false) }
    Popup(
        if (b.balance > 0) "Kasbon tersimpan" else "Pembayaran berhasil",
        { vm.receipt = null },
        footer = { Action("Transaksi baru") { vm.receipt = null } },
    ) {
        Title(money(b.total), 30)
        if (b.balance > 0) PairRow("Sisa tagihan", money(b.balance))
        if (b.method == "Kombinasi") {
            PairRow("Tunai", money(b.cashPart))
            PairRow("QRIS", money(b.qrisPart))
        }
        if (b.method in listOf("Cash", "Kombinasi")) {
            Text("Kembalian tunai", color = muted)
            Title(money(b.cashChange), 26)
            if (b.changeSaved > 0) PairRow("Dititipkan", money(b.changeSaved))
        }
        PairRow(if (b.queue > 0) "Antrean" else "Pesanan", b.ticket)
        if (b.atTable().isNotBlank()) Text(b.atTable())
        TextButton({ details = !details }) { Text(if (details) "Tutup detail" else "Lihat detail") }
        if (details) Detail(b)
        PrintButton(vm, s.receiptShop(), b)
        if (s.has("Dapur")) PrintButton(vm, s.receiptShop(), b, true)
        if (s.has("Survei")) {
            if (survey) Survey(b, vm) else TextButton({ survey = true }) { Text("Beri penilaian") }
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
        if (line.displayOption.isNotBlank()) Text(line.displayOption, color = muted)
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
        if (b.method !in listOf("Saldo", "Kombinasi")) PairRow("Dari ${b.method}", money(b.total - b.saldoUsed))
    }
    if (b.method == "Kombinasi") {
        PairRow("Tunai", money(b.cashPart))
        PairRow("QRIS", money(b.qrisPart))
    }
    if (b.method in listOf("Cash", "Kombinasi")) {
        PairRow("Uang diterima", money(b.received))
        PairRow("Kembalian tunai", money(b.cashChange))
        if (b.changeSaved > 0L) PairRow("Dititipkan", money(b.changeSaved))
    }
    if (b.reason.isNotEmpty()) Text("${b.reversed} · ${b.reason}")
}

@Composable
fun Orders(s: Store, vm: Register, open: Boolean, resume: (Boolean) -> Unit) {
    var query by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Semua") }
    var date by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf<Bill?>(null) }
    fun reopen(b: Bill, pay: Boolean) {
        vm.edit({
            detail = null
            resume(pay)
        }) { current ->
            val d = current.draft
            require(d.id == b.id || d.emptyCart()) { "Simpan atau kosongkan keranjang dahulu" }
            require(current.open.contains(b)) { "Pesanan berubah, pilih ulang" }
            val next = current.copy(draft = if (d.id == b.id) d else b)
            if (pay) next.checkOrder()
            next
        }
    }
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
                CalendarField("Tanggal transaksi", date, emptyLabel = "Semua tanggal") { date = it }
                Options(listOf("Semua", "Cash", "QRIS", "Kombinasi", "Kasbon", "Saldo"), method) { method = it }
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
                if (open)
                    Row(horizontalArrangement = gap) {
                        TextButton({ detail = b }) { Text("Detail") }
                        OutlinedButton({ reopen(b, false) }, shape = round) { Text("Lanjutkan") }
                        Button({ reopen(b, true) }, shape = round) { Text("Bayar") }
                    }
            }
            HorizontalDivider()
        }
    }
    detail?.let { b ->
        var reverse by remember { mutableStateOf(false) }
        Popup(if (open) "Open Bill" else "Riwayat transaksi", { detail = null }) {
            Detail(b)
            if (open) Action("Lanjutkan pesanan") { reopen(b, false) }
            else if (b.paid.isNotBlank()) PrintButton(vm, s.receiptShop(), b)
            if (s.has("Dapur") && b.reversed.isEmpty())
                PrintButton(vm, s.receiptShop(), s.location(b), true)
            if (b.reversed.isEmpty() && vm.manager) {
                val label = if (open) "Batalkan bill" else "Refund penuh"
                if (!reverse)
                    TextButton({ reverse = true }) {
                        Text(label, color = MaterialTheme.colorScheme.error)
                    }
                else {
                    var reason by remember { mutableStateOf("") }
                    var returned by remember { mutableStateOf(setOf<String>()) }
                    Field("Alasan", reason) { reason = it }
                    val shortage = if (open) 0L else s.refundPointShortage(b)
                    if (shortage > 0) {
                        Text(
                            "Refund tertunda. Kurang $shortage poin. Lepas poin di Open Bill atau periksa transaksi penukaran sebelum mengembalikan dana.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (!open) {
                        Text(
                            "Kembalikan dana Cash/QRIS secara terpisah. Pilih barang yang kembali ke stok."
                        )
                        if (b.saldoUsed > 0)
                            PairRow("Otomatis kembali ke saldo", money(b.saldoUsed))
                        b.collections
                            .filter { it.method != "Saldo" }
                            .groupBy { it.method }
                            .forEach { (method, payments) ->
                                PairRow("Kembalikan $method", money(payments.sumOf { it.amount }))
                            }
                        if (b.changeSaved > 0)
                            Text("Titipan kembalian tetap tersimpan sebagai saldo pelanggan.")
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
                    TextButton({ reverse = false }) { Text("Kembali ke detail") }
                    Button(
                        enabled = reason.isNotBlank() && shortage == 0L,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            ),
                        shape = round,
                        onClick = {
                            vm.edit({ detail = null }) {
                                (if (open) it.cancel(b.id, reason)
                                    else it.refund(b.id, reason, returned, vm.actor))
                                    .log(vm.actor, "$label #${b.number} · $reason")
                            }
                        },
                    ) {
                        Text(
                            "$label · ${money(if (b.method == "Kasbon") b.total - b.balance else b.total)}"
                        )
                    }
                }
            }
        }
    }
}
