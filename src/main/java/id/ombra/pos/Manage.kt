package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.*
import java.time.LocalDate

@Composable
fun Products(s: Store, vm: Register) {
    var edit by remember { mutableStateOf<Item?>(null) }
    var bundle by remember { mutableStateOf(false) }
    fun launch(p: Item?, pack: Boolean) {
        bundle = pack
        edit = p ?: Item("", if (pack) "Paket" else s.shop.groups.first(), 0)
    }
    LazyColumn(verticalArrangement = gap) {
        item {
            Action("Tambah produk satuan") { launch(null, false) }
            TextButton({ launch(null, true) }) { Text("Tambah paket bundling") }
        }
        items(s.items) { p ->
            Column(
                Modifier.fillMaxWidth()
                    .clickable { launch(p, p.parts.isNotEmpty()) }
                    .padding(vertical = 8.dp)
            ) {
                PairRow(p.name, money(p.price))
                Text(p.group + (if (p.active) "" else " · Nonaktif"), color = muted)
            }
            HorizontalDivider()
        }
    }
    edit?.let { p ->
        var name by remember { mutableStateOf(p.name) }
        var group by remember { mutableStateOf(p.group) }
        var price by remember { mutableStateOf(if (p.price == 0L) "" else p.price.toString()) }
        var cost by remember { mutableStateOf(p.cost?.toString().orEmpty()) }
        var active by remember { mutableStateOf(p.active) }
        var track by remember { mutableStateOf(p.stock != null) }
        var stock by remember { mutableStateOf(p.stock?.toString() ?: "0") }
        var min by remember { mutableStateOf(p.minimum.toString()) }
        var parts by remember { mutableStateOf(p.parts) }
        Popup(if (bundle) "Paket tetap" else "Produk satuan", { edit = null }) {
            Field("Nama", name) { name = it }
            Options(s.shop.groups, group) { group = it }
            Field("Kategori atau nama baru", group) { group = it }
            if (bundle) {
                Title("Isi paket", 16)
                if (s.items.none { it.parts.isEmpty() }) Text("Tambahkan produk satuan dahulu.")
                s.items
                    .filter { it.parts.isEmpty() }
                    .forEach { unit ->
                        val q = parts[unit.id] ?: 0
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(unit.name, Modifier.weight(1f))
                            TextButton(
                                {
                                    parts =
                                        if (q == 1) parts - unit.id else parts + (unit.id to q - 1)
                                },
                                enabled = q > 0,
                            ) {
                                Text("−")
                            }
                            Text("$q")
                            TextButton({ parts = parts + (unit.id to q + 1) }, enabled = q < 999) {
                                Text("+")
                            }
                        }
                    }
                PairRow(
                    "Harga normal",
                    money(parts.entries.sumOf { s.item(it.key).price * it.value }),
                )
            } else {
                Field("Modal per unit (opsional)", cost, true) { cost = it }
                Toggle("Kelola stok", track) { track = it }
                if (track) {
                    Field("Stok fisik", stock, true) { stock = it }
                    Field("Batas minimum", min, true) { min = it }
                }
            }
            Field("Harga jual (Rp)", price, true) { price = it }
            Toggle("Aktif", active) { active = it }
            Action("Simpan", !bundle || parts.isNotEmpty()) {
                vm.edit({ edit = null }) {
                    val count = if (track) stock.toIntOrNull() ?: error("Stok") else null
                    it.put(
                        Item(
                            name.trim(),
                            group.trim(),
                            price.toLongOrNull() ?: 0,
                            cost.toLongOrNull(),
                            count,
                            min.toIntOrNull() ?: 0,
                            parts,
                            active,
                            p.id,
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun Toggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(value, change)
    }
}

@Composable
fun Inventory(s: Store, vm: Register) {
    var item by remember { mutableStateOf<Item?>(null) }
    LazyColumn(verticalArrangement = gap) {
        item {
            Text(
                "Ketuk produk untuk mencatat perubahan stok. Aktifkan pelacakan melalui menu Produk."
            )
        }
        items(s.items.filter { it.stock != null }) { p ->
            val held = s.reserved(p.id)
            val left = p.stock!! - held
            Column(Modifier.fillMaxWidth().clickable { item = p }.padding(vertical = 8.dp)) {
                PairRow(
                    p.name,
                    if (left == 0) "Habis"
                    else if (left <= p.minimum) "$left · Menipis" else "$left tersedia",
                )
                Text("Fisik ${p.stock} · Dicadangkan $held", color = muted)
            }
            HorizontalDivider()
        }
        item { Title("Riwayat stok", 18) }
        items(s.changes) {
            PairRow(it.name, "${it.before ?: "—"} → ${it.after ?: "—"}")
            Text("${it.time} · ${it.reason}", color = muted)
        }
    }
    item?.let { p ->
        var kind by remember { mutableStateOf("Masuk") }
        var qty by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        Popup(p.name, { item = null }) {
            Options(listOf("Masuk", "Keluar", "Rusak", "Hitung fisik"), kind) { kind = it }
            Field("Jumlah", qty, true) { qty = it }
            Field("Alasan", note) { note = it }
            Action("Simpan", note.isNotBlank() && qty.toIntOrNull() != null) {
                vm.edit({ item = null }) {
                    val old = it.item(p.id)
                    val next =
                        when (kind) {
                            "Masuk" -> Math.addExact(old.stock!!, qty.toInt())
                            "Hitung fisik" -> qty.toInt()
                            else -> old.stock!! - qty.toInt()
                        }
                    it.put(old.copy(stock = next), "$kind · $note")
                }
            }
        }
    }
}

@Composable
fun Expenses(s: Store, vm: Register) {
    var add by remember { mutableStateOf(false) }
    LazyColumn(verticalArrangement = gap) {
        item { Action("Tambah pengeluaran") { add = true } }
        items(s.expenses) {
            PairRow(it.name, money(it.amount))
            Text(
                "${it.date} · ${it.category} · ${it.source} · " +
                    if (it.purchase) "Persediaan" else "Operasional",
                color = muted,
            )
            if (it.note.isNotBlank()) Text(it.note)
            HorizontalDivider()
        }
    }
    if (add)
        Popup("Pengeluaran", { add = false }) {
            var name by remember { mutableStateOf("") }
            var date by remember { mutableStateOf(LocalDate.now().toString()) }
            var category by remember { mutableStateOf("Operasional") }
            var source by remember { mutableStateOf("Kas tunai") }
            var amount by remember { mutableStateOf("") }
            var note by remember { mutableStateOf("") }
            var purchase by remember { mutableStateOf(false) }
            Field("Nama", name) { name = it }
            Options(s.shop.categories, category) { category = it }
            Field("Kategori atau nama baru", category) { category = it }
            Field("Tanggal YYYY-MM-DD", date) { date = it }
            Field("Nominal (Rp)", amount, true) { amount = it }
            Field("Sumber pembayaran", source) { source = it }
            Toggle("Pembelian persediaan", purchase) { purchase = it }
            Field("Catatan", note) { note = it }
            val valid =
                listOf(name, category, source).all { it.isNotBlank() } &&
                    (amount.toLongOrNull() ?: 0) > 0 &&
                    runCatching { LocalDate.parse(date) }.isSuccess
            Action("Simpan", valid) {
                val e = Expense(name, category, amount.toLong(), source, date, purchase, note)
                vm.edit({ add = false }) {
                    it.copy(
                        expenses = listOf(e) + it.expenses,
                        shop = it.shop.copy(categories = (it.shop.categories + category).distinct()),
                    )
                }
            }
        }
}
