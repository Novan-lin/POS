package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
private fun TableGrid(s: Store, moving: Boolean = false, select: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val count = (maxWidth.value / 138).toInt().coerceIn(1, 6)
        Column(verticalArrangement = gap) {
            s.tables.chunked(count).forEach { row ->
                Row(horizontalArrangement = gap) {
                    row.forEach { name ->
                        val busy = s.inUse(name)
                        val held = s.open.filter { it.table == name }
                        val subtitle =
                            when {
                                held.isNotEmpty() -> "${held.size} Open Bill · ${money(held.sumOf { it.total })}"
                                s.draft.table == name -> "Di keranjang"
                                busy -> "Terisi"
                                else -> "Tersedia"
                            }
                        Surface(
                            onClick = { select(name) },
                            enabled = !moving || !busy,
                            modifier = Modifier.weight(1f),
                            shape = round,
                            color = if (busy) Color(0xffffedd6) else mint,
                            contentColor = if (busy) Color(0xff83420a) else forest,
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Title(name, 18)
                                Text(subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    repeat(count - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun TablePicker(s: Store, vm: Register) {
    val from = s.draft.table
    var show by remember { mutableStateOf(false) }
    OutlinedButton({ show = true }, shape = round, modifier = Modifier.fillMaxWidth()) {
        Text(if (from.isBlank()) "Pilih meja" else "Meja $from · Pindah")
    }
    if (show)
        Popup(if (from.isBlank()) "Pilih meja" else "Pindah dari $from", { show = false }) {
            if (from.isNotBlank())
                Text("Pilih meja kosong untuk memindahkan seluruh pesanan aktif.", color = muted)
            TableGrid(s, from.isNotBlank()) { name ->
                vm.edit({ show = false }) { current ->
                    require(current.draft.id == s.draft.id)
                    if (from.isEmpty()) current.chooseTable(name)
                    else current.moveTable(from, name).log(vm.actor, "Pindah meja $from ke $name")
                }
            }
            if (from.isNotBlank() && s.open.none { it.id == s.draft.id })
                TextButton({
                    vm.edit({ show = false }) {
                        it.copy(draft = it.draft.copy(table = "", visit = ""))
                    }
                }) {
                    Text("Lepas meja dari keranjang")
                }
        }
}

@Composable
fun TablesScreen(s: Store, vm: Register, checkout: () -> Unit) {
    var selected by remember { mutableStateOf("") }
    var moving by remember { mutableStateOf(false) }
    var merging by remember { mutableStateOf(false) }
    var finish by remember { mutableStateOf(false) }
    val busy = s.tables.count { s.inUse(it) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = gap) {
        PairRow("${s.tables.size-busy} tersedia", "$busy terisi")
        TableGrid(s) { name ->
            if (s.inUse(name)) selected = name else vm.edit(checkout) { it.chooseTable(name) }
        }
        Text(
            "Meja tetap terisi setelah pembayaran. Tekan Selesai Meja saat tamu pergi.",
            color = muted,
        )
    }
    if (selected.isBlank()) return
    val name = selected
    fun close() {
        selected = ""
        moving = false
        merging = false
        finish = false
    }
    val helds = s.open.filter { it.table == name }
    val held = helds.firstOrNull()
    val current = s.draft.table == name
    Popup("Meja $name", { close() }) {
        when {
            moving -> {
                Text("Pilih meja tujuan yang tersedia.")
                TableGrid(s, true) { target ->
                    vm.edit({ close() }) {
                        it.moveTable(name, target).log(vm.actor, "Pindah meja $name ke $target")
                    }
                }
            }
            merging -> {
                Text("Gabungkan pesanan meja $name ke meja aktif lain. Tagihan tetap terpisah dan tidak mengubah nominal.")
                s.tables.filter { it != name && s.inUse(it) }.forEach { target ->
                    OutlinedButton({
                        vm.edit({ close() }) { it.mergeTables(name, target).log(vm.actor, "Gabung meja $name ke $target") }
                    }, Modifier.fillMaxWidth()) { Text("Gabung ke $target") }
                }
                TextButton({ merging = false }) { Text("Batal") }
            }
            finish -> {
                Text("Tamu sudah pergi dan meja siap digunakan kembali?")
                Action("Ya, selesaikan meja") {
                    vm.edit({ close() }) {
                        it.finishTable(name).log(vm.actor, "Selesai meja $name")
                    }
                }
            }
            else -> {
                helds.forEach { PairRow("Open Bill · ${it.ticket}", money(it.total)) }
                if (helds.size > 1) helds.forEach { bill ->
                    OutlinedButton({
                        vm.edit({ close(); checkout() }) {
                            val found = it.open.find { open -> open.id == bill.id && open == bill }
                            require(found != null && (it.draft.emptyCart() || it.draft.id == bill.id)) {
                                "Simpan atau tutup keranjang lain dahulu"
                            }
                            it.copy(draft = if (it.draft.id == bill.id) it.draft else found)
                        }
                    }) { Text("Buka ${bill.ticket} · ${money(bill.total)}") }
                }
                if (current) PairRow("Keranjang", money(s.draft.total))
                val orders =
                    s.history.filter { it.visit == s.seated[name] && it.reversed.isBlank() }
                orders.forEach { PairRow("${it.ticket} · ${it.method}", money(it.total)) }
                Action(
                    if (current) "Kembali ke pesanan"
                    else if (held != null) "Lanjutkan Open Bill" else "Tambah pesanan"
                ) {
                    vm.edit({
                        close()
                        checkout()
                    }) { store ->
                        require(store.draft.emptyCart() || store.draft.table == name) {
                            "Simpan atau kosongkan keranjang lain dahulu"
                        }
                        store.chooseTable(name)
                    }
                }
                OutlinedButton({ moving = true }, shape = round) { Text("Pindah meja") }
                if (s.tables.any { it != name && s.inUse(it) })
                    TextButton({ merging = true }) { Text("Gabung meja aktif") }
                val pending = s.pendingTickets(name)
                if (pending.isNotEmpty()) {
                    Text("Selesaikan tiket ${pending.joinToString { it.ticket }} di Pesanan dahulu.")
                    if (!s.has("Dapur") && !s.has("Antrean"))
                        Text("Aktifkan kembali Dapur atau Antrean di Pengaturan.")
                }
                val canFinish =
                    pending.isEmpty() &&
                    held == null &&
                        name in s.seated &&
                        (!current ||
                            (s.draft.lines.isEmpty() &&
                                s.draft.customer.isBlank() &&
                                s.draft.note.isBlank()))
                TextButton({ finish = true }, enabled = canFinish) { Text("Selesai Meja") }
                if (
                    !canFinish && pending.isEmpty() &&
                        current &&
                        held == null &&
                        s.draft.lines.isEmpty() &&
                        s.draft.customer.isBlank() &&
                        s.draft.note.isBlank()
                ) {
                    TextButton({
                        vm.edit({ close() }) {
                            require(it.draft == s.draft)
                            it.copy(draft = Bill())
                        }
                    }) {
                        Text("Batalkan pilihan meja")
                    }
                } else if (!canFinish)
                    Text("Bayar atau batalkan pesanan yang masih terbuka dahulu.", color = muted)
            }
        }
    }
}

@Composable
fun TableSettings(s: Store, vm: Register) {
    if (!vm.owner) return
    var show by remember { mutableStateOf(false) }
    var original by remember { mutableStateOf<String?>(null) }
    var value by remember { mutableStateOf("") }
    OutlinedButton({ show = true }) { Text("Kelola meja (${s.tables.size})") }
    if (show)
        Popup(
            "Meja · ${s.outletLabel}",
            {
                show = false
                original = null
                value = ""
            },
        ) {
            Field(if (original == null) "Nama meja baru" else "Ganti nama $original", value) {
                value = it
            }
            fun save(newName: String?) {
                val old = original
                vm.edit({
                    original = null
                    value = ""
                }) {
                    it.configureTable(old, newName, vm.owner)
                }
            }
            Action(if (original == null) "Tambah meja" else "Simpan nama", value.isNotBlank()) {
                save(value)
            }
            if (original != null)
                Row {
                    TextButton({
                        original = null
                        value = ""
                    }) {
                        Text("Batal")
                    }
                    TextButton({ save(null) }) { Text("Hapus meja") }
                }
            s.tables.forEach { name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f))
                    if (s.inUse(name)) Text("Terisi", color = muted)
                    else
                        TextButton({
                            original = name
                            value = name
                        }) {
                            Text("Edit")
                        }
                }
            }
        }
}
