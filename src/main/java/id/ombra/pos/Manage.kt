package id.ombra.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Semua") }
    var adding by remember { mutableStateOf(false) }
    val found =
        s.items.filter {
            (category == "Semua" || category == it.group) && it.name.contains(query, true)
        }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxWidth < 600.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
        val controls: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
                Transfer(vm, s, false)
                Box {
                    Button({ adding = true }, shape = round, contentPadding = PaddingValues(12.dp)) {
                        Icon(Icons.Default.Add, null)
                        Text("Tambah")
                    }
                    DropdownMenu(adding, { adding = false }) {
                        DropdownMenuItem(
                            { Text("Produk satuan") },
                            {
                                adding = false
                                launch(null, false)
                            },
                        )
                        if (s.has("Resep"))
                            DropdownMenuItem(
                                { Text("Bahan baku") },
                                {
                                    adding = false
                                    launch(Item("", "Bahan baku", 1, stock = 0, unit = "g"), false)
                                },
                            )
                        if (s.has("Paket"))
                            DropdownMenuItem(
                                { Text("Paket bundling") },
                                {
                                    adding = false
                                    launch(null, true)
                                },
                            )
                    }
                }
            }
        }
        if (compact) Column(verticalArrangement = gap) {
            Field("Cari produk", query) { query = it }
            controls()
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = gap) {
            Box(Modifier.weight(1f)) { Field("Cari produk", query) { query = it } }
            controls()
        }
    }
    Options(listOf("Semua") + s.shop.groups, category) { category = it }
    BoxWithConstraints {
        val detailed = maxWidth >= 680.dp && androidx.compose.ui.platform.LocalDensity.current.fontScale <= 1.25f
        LazyColumn {
            if (found.isEmpty())
                item {
                    Text(
                        if (s.items.isEmpty()) "Pilih Tambah untuk membuat produk pertama."
                        else "Produk tidak ditemukan. Coba kategori atau kata kunci lain.",
                        color = muted,
                    )
                }
            else
                item {
                    Row(
                        Modifier.fillMaxWidth()
                            .background(androidx.compose.ui.graphics.Color(0xfff1f5f3), round)
                            .padding(12.dp)
                    ) {
                        Text("Nama produk", Modifier.weight(2f), color = muted)
                        if (detailed) {
                            Text("Kategori", Modifier.weight(1f), color = muted)
                            Text("Stok tersedia", Modifier.weight(1f), color = muted)
                            Text("Status", Modifier.weight(1f), color = muted)
                        }
                        Text(
                            "Harga jual",
                            Modifier.weight(1.3f),
                            textAlign = TextAlign.End,
                            color = muted,
                        )
                        Spacer(Modifier.width(32.dp))
                    }
                }
            items(found, key = { it.id }) { p ->
                val stock = p.stock?.let { (it - s.reserved(p.id)).toString() } ?: "—"
                val status = if (p.active) "Aktif" else "Nonaktif"
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 62.dp)
                        .clickable { launch(p, p.parts.isNotEmpty()) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(2f)) {
                        Text(p.name, fontWeight = FontWeight.SemiBold)
                        if (!detailed) Text("${p.group} · $status", fontSize = 13.sp, color = muted)
                    }
                    if (detailed) {
                        Text(p.group, Modifier.weight(1f), color = muted)
                        Text(stock, Modifier.weight(1f))
                        Text(status, Modifier.weight(1f), color = if (p.active) green else muted)
                    }
                    Text(
                        if (p.unit.isNotEmpty()) "per ${p.unit}" else money(p.price),
                        Modifier.weight(1.3f),
                        textAlign = TextAlign.End,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        "Edit ${p.name}",
                        Modifier.width(32.dp),
                        tint = muted,
                    )
                }
                HorizontalDivider()
            }
        }
    }
    edit?.let { p ->
        var name by remember { mutableStateOf(p.name) }
        var group by remember { mutableStateOf(p.group) }
        var price by remember { mutableStateOf(if (p.price == 0L) "" else p.price.toString()) }
        var cost by remember { mutableStateOf(p.cost?.toString().orEmpty()) }
        var active by remember { mutableStateOf(p.active) }
        var favorite by remember { mutableStateOf(p.favorite) }
        var modifierGroups by remember { mutableStateOf(p.modifierGroups) }
        var track by remember { mutableStateOf(p.stock != null) }
        var stock by remember { mutableStateOf(p.stock?.toString() ?: "0") }
        var min by remember { mutableStateOf(p.minimum.toString()) }
        var parts by remember { mutableStateOf(p.parts) }
        val raw = p.unit != ""
        var unit by remember { mutableStateOf(p.unit) }
        var recipe by remember { mutableStateOf(p.recipe) }
        var code by remember { mutableStateOf(p.barcode) }
        var expiry by remember { mutableStateOf(p.expiry) }
        var tax by remember { mutableStateOf(p.taxRate.toString()) }
        var bulk by remember { mutableStateOf(p.bulkQty.toString()) }
        var offer by remember { mutableStateOf(p.bulkPrice.toString()) }
        Popup(
            if (raw) "Bahan baku" else if (bundle) "Paket tetap" else "Produk satuan",
            { edit = null },
        ) {
            Field("Nama", name) { name = it }
            Options(s.shop.groups, group) { group = it }
            Field("Kategori atau nama baru", group) { group = it }
            if (bundle) {
                Title("Isi paket", 16)
                if (s.items.none { it.parts.isEmpty() && it.unit.isBlank() })
                    Text("Tambahkan produk satuan dahulu.")
                s.items
                    .filter { it.parts.isEmpty() && it.unit.isBlank() }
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
                Field("Modal per unit (opsional)", cost, rupiah = true) { cost = it }
                if (raw) {
                    if (s.items.any { it.id == p.id }) Text("Satuan · $unit")
                    else Options(listOf("g", "ml", "pcs"), unit) { unit = it }
                }
                if (!raw && s.has("Resep") && s.items.any { it.unit != "" }) {
                    Title("Resep per sajian", 16)
                    s.items
                        .filter { it.unit != "" }
                        .forEach { ingredient ->
                            Field(
                                "${ingredient.name} (${ingredient.unit})",
                                recipe[ingredient.id]?.toString().orEmpty(),
                                true,
                            ) { v ->
                                val n = v.toIntOrNull() ?: 0
                                recipe =
                                    if (n == 0) recipe - ingredient.id
                                    else recipe + (ingredient.id to n)
                                if (recipe.isNotEmpty()) track = false
                            }
                        }
                }
                if (!raw && recipe.isEmpty()) Toggle("Kelola stok", track) { track = it }
                if (track) {
                    Field("Stok fisik", stock, true) { stock = it }
                    Field("Batas minimum", min, true) { min = it }
                }
            }
            if (s.has("Kedaluwarsa") || p.expiry.isNotBlank()) CalendarField("Tanggal kedaluwarsa", expiry, emptyLabel = "Tidak ditentukan") { expiry = it }
            if (!raw && s.has("Barcode")) {
                Field("Barcode (opsional)", code) { code = it }
                Text("Pindai atau ketik kode unik pada kemasan agar produk mudah dicari di Kasir. Kosongkan untuk menu tanpa barcode.", color = muted)
            }
            if (!raw && s.has("Pajak")) Field("Pajak (%)", tax, true) { tax = it }
            if (!raw && s.has("Grosir")) {
                Field("Minimal grosir (0 untuk nonaktif)", bulk, true) { bulk = it }
                if ((bulk.toIntOrNull() ?: 0) > 0)
                    Field("Harga grosir per unit", offer, rupiah = true) { offer = it }
            }
            if (!raw) Field("Harga jual (Rp)", price, rupiah = true) { price = it }
            if (!raw) {
                Toggle("Favorit di kasir", favorite) { favorite = it }
                ModifierEditor(modifierGroups, s.items.filter { it.unit.isNotBlank() }) { modifierGroups = it }
            }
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
                            code.trim(),
                            expiry,
                            unit,
                            recipe,
                            tax.ifBlank { "0" }.toInt(),
                            bulk.ifBlank { "0" }.toInt(),
                            offer.toLongOrNull() ?: 0,
                            favorite = favorite && !raw,
                            modifierGroups = if (raw) emptyList() else modifierGroups,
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
            if (s.has("Kedaluwarsa")) {
                val alerts = s.expiryWarnings()
                if (alerts.isNotEmpty()) {
                    Title("Peringatan kedaluwarsa", 18)
                    alerts.forEach {
                        val expired = it.expiry < LocalDate.now().toString()
                        PairRow(it.name, if (expired) "Lewat ${dateLabel(it.expiry)}" else "Segera ${dateLabel(it.expiry)}")
                    }
                }
            }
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
                Text("Fisik ${p.stock} ${p.unit} · Dicadangkan $held", color = muted)
            }
            HorizontalDivider()
        }
        val prepared = s.items.filter { it.active && (it.recipe.isNotEmpty() || it.parts.isNotEmpty()) }
        if (prepared.isNotEmpty()) {
            item {
                Title("Estimasi produk siap dibuat", 18)
                Text("Memperhitungkan stok bahan, paket, Open Bill dan keranjang aktif.", color = muted)
            }
            items(prepared, key = { "kapasitas-${it.id}" }) { product ->
                val capacity = s.productionCapacity(product)
                val cost = runCatching { s.estimatedCost(product) }.getOrNull()
                PairRow(product.name, capacity?.let { "$it porsi" } ?: "Tidak dibatasi stok")
                Text("HPP per porsi: ${cost?.let(::money) ?: "Belum lengkap"}", color = muted)
                HorizontalDivider()
            }
        }
        item { Title("Riwayat stok", 18) }
        items(s.changes) {
            PairRow(it.name, "${it.before ?: "—"} → ${it.after ?: "—"}")
            Text("${it.time} · ${it.reason}", color = muted)
        }
    }
    item?.let { p ->
        var kind by remember(p.id) { mutableStateOf("Masuk") }
        var qty by remember(p.id) { mutableStateOf("") }
        var note by remember(p.id) { mutableStateOf("") }
        val units = stockUnits(p.unit)
        var unit by remember(p.id) { mutableStateOf(units.first()) }
        val amount = baseUnits(qty, unit, p.unit)
        Popup(p.name, { item = null }) {
            Options(listOf("Masuk", "Keluar", "Rusak", "Hitung fisik"), kind) { kind = it }
            if (units.size > 1) Options(units, unit) { unit = it; qty = "" }
            Field("Jumlah ($unit)", qty, numeric = unit !in listOf("kg", "L"), decimal = unit in listOf("kg", "L")) { qty = it }
            if (amount != null && unit != units.first()) PairRow("Dalam satuan stok", "$amount ${units.first()}")
            if (qty.isNotBlank() && amount == null) Text("Masukkan jumlah yang setara dengan satuan stok utuh.", color = MaterialTheme.colorScheme.error)
            Field("Alasan", note) { note = it }
            Action("Simpan", note.isNotBlank() && (amount ?: -1) >= (if (kind == "Hitung fisik") 0 else 1)) {
                vm.edit({ item = null }) {
                    require(vm.manager)
                    it.adjustStock(p.id, kind, requireNotNull(amount), note, vm.actor)
                }
            }
        }
    }
}

@Composable
fun Expenses(s: Store, vm: Register) {
    var add by remember { mutableStateOf(false) }
    LazyColumn(verticalArrangement = gap) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button({ add = true }, shape = round) { Text("Tambah pengeluaran") }
            }
        }
        if (s.expenses.isEmpty()) item { Text("Belum ada pengeluaran tercatat.", color = muted) }
        items(s.expenses) {
            PairRow(it.name, money(it.amount))
            Text(
                "${dateLabel(it.date)} · ${it.category} · ${it.source} · " +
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
            CalendarField("Tanggal pengeluaran", date) { date = it }
            Field("Nominal (Rp)", amount, rupiah = true) { amount = it }
            Options(listOf("Kas tunai", "Bank", "Pribadi"), source) { source = it }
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
                        expenses =
                            listOf(
                                e.copy(
                                    shift =
                                        if (e.source.trim().equals("Kas tunai", true)) it.shiftId()
                                        else ""
                                )
                            ) + it.expenses,
                        shop = it.shop.copy(categories = (it.shop.categories + category).distinct()),
                    )
                }
            }
        }
}
