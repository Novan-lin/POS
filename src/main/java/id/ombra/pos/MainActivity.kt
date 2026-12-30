package id.ombra.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel

val forest = Color(0xff103e32)
val green = Color(0xff066c50)
val mint = Color(0xffe6f5ee)
val ink = Color(0xff17221d)
val muted = Color(0xff596760)
val round = RoundedCornerShape(10.dp)
val gap = Arrangement.spacedBy(10.dp)
val screens =
    listOf(
        "Kasir",
        "Open Bill",
        "Riwayat",
        "Produk",
        "Inventori",
        "Pengeluaran",
        "Laporan",
        "Pengaturan",
        "Shift",
        "Pegawai",
        "Pelanggan",
        "Pesanan",
        "Meja",
    )
private val navDrawables =
    mapOf(
        1 to R.drawable.nav_bill,
        4 to R.drawable.nav_stock,
        8 to R.drawable.nav_shift,
        11 to R.drawable.nav_kitchen,
        12 to R.drawable.nav_tables,
    )
val icons =
    listOf(
        Icons.Default.ShoppingCart,
        Icons.Default.DateRange,
        Icons.AutoMirrored.Filled.List,
        Icons.Default.AddCircle,
        Icons.Default.Check,
        Icons.Default.Edit,
        null,
        Icons.Default.Settings,
        Icons.Default.Refresh,
        Icons.Default.Person,
        Icons.Default.AccountBox,
        Icons.AutoMirrored.Filled.List,
        Icons.Default.Place,
    )

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OmbraTheme { App(viewModel()) } }
    }
}

@Composable
fun OmbraTheme(content: @Composable () -> Unit) {
    val font = FontFamily(Font(R.font.jakarta))
    val t = Typography()
    MaterialTheme(
        colorScheme =
            lightColorScheme(
                primary = green,
                onPrimary = Color.White,
                surface = Color.White,
                onSurface = ink,
                primaryContainer = mint,
                outlineVariant = Color(0xffe1e7e4),
            ),
        typography =
            t.copy(
                bodyLarge = t.bodyLarge.copy(fontFamily = font, letterSpacing = 0.sp),
                bodyMedium = t.bodyMedium.copy(fontFamily = font, letterSpacing = 0.sp),
                labelLarge = t.labelLarge.copy(fontFamily = font, letterSpacing = 0.sp),
            ),
    ) {
        content()
    }
}

@Composable
fun Title(value: String, size: Int = 22) {
    Text(
        value,
        Modifier.semantics { heading() },
        fontSize = size.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = (size + 6).sp,
    )
}

@Composable
fun Action(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled, shape = round) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    numeric: Boolean = false,
    secret: Boolean = false,
    rupiah: Boolean = false,
    help: (() -> Unit)? = null,
    decimal: Boolean = false,
    update: (String) -> Unit,
) {
    val digitsOnly = numeric || rupiah
    OutlinedTextField(
        value,
        {
            if (
                it.length <= (if (digitsOnly || decimal) 12 else 120) &&
                    (!digitsOnly || it.all { c -> c in '0'..'9' }) &&
                    (!decimal || (it.all { c -> c in "0123456789,." } && it.count { c -> c == ',' || c == '.' } <= 1))
            )
                update(it)
        },
        Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        leadingIcon =
            when (label) {
                "Cari produk", "Cari atau pindai barcode" -> {
                    { Icon(Icons.Default.Search, null) }
                }
                "Nama pelanggan" -> {
                    { Icon(Icons.Default.Person, null) }
                }
                else -> null
            },
        trailingIcon =
            if (label.startsWith("Cari") && value.isNotEmpty()) {
                { IconButton({ update("") }) { Icon(Icons.Default.Close, "Hapus pencarian") } }
            } else if (help != null) {
                { IconButton(help) { Icon(Icons.Default.Info, "Cara pakai barcode") } }
            } else null,
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xffcbd6d0)),
        shape = round,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when {
                        digitsOnly -> KeyboardType.Number
                        decimal -> KeyboardType.Decimal
                        secret -> KeyboardType.Password
                        else -> KeyboardType.Text
                    }
            ),
        visualTransformation =
            when {
                secret -> PasswordVisualTransformation()
                rupiah -> Rupiah
                else -> VisualTransformation.None
            },
    )
}

@Composable
fun Options(values: List<String>, selected: String, select: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = gap,
    ) {
        values.forEach {
            val active = it == selected
            TextButton(
                { select(it) },
                modifier = Modifier.heightIn(min = 48.dp).semantics { this.selected = active },
                shape = round,
                colors =
                    ButtonDefaults.textButtonColors(
                        containerColor = if (active) mint else Color.Transparent,
                        contentColor = if (active) green else muted,
                    ),
            ) {
                Text(it, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
fun Popup(
    title: String,
    close: () -> Unit,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    headerAction: (@Composable () -> Unit)? = null,
    body: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            Modifier.imePadding().widthIn(max = 560.dp).fillMaxWidth(.94f),
            shape = RoundedCornerShape(20.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Title(title, 19) }
                    headerAction?.invoke()
                    IconButton(close) { Icon(Icons.Default.Close, "Tutup") }
                }
                Column(
                    Modifier.fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    verticalArrangement = gap,
                    content = body,
                )
                if (footer != null) {
                    HorizontalDivider()
                    Column(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalArrangement = gap,
                        content = footer,
                    )
                }
            }
        }
    }
}

@Composable
fun PickMenu(label: String, choices: List<String>, select: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ expanded = true }, shape = round) {
            Text(label, Modifier.weight(1f, fill = false))
            Icon(Icons.Default.ArrowDropDown, "Pilihan")
        }
        DropdownMenu(expanded, { expanded = false }) {
            choices.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        expanded = false
                        select(name)
                    },
                )
            }
        }
    }
}

@Composable
fun PairRow(left: String, right: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(left, Modifier.weight(1.2f))
        Text(
            right,
            Modifier.weight(1f),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
fun App(vm: Register) {
    val s = vm.data
    fun allowed(i: Int) =
        s != null &&
            when (i) {
                1 -> s.has("Open Bill")
                3,
                4,
                6 -> vm.manager
                7 -> vm.owner
                8 -> s.has("Shift")
                10 -> s.has("Pelanggan")
                11 -> s.has("Dapur") || s.has("Antrean")
                else -> true
            }
    var screen by rememberSaveable(s?.outletId) { mutableIntStateOf(0) }
    var menu by remember(s?.outletId) { mutableStateOf(false) }
    var cart by rememberSaveable(s?.outletId) { mutableStateOf(false) }
    var payment by rememberSaveable(s?.outletId) { mutableStateOf("") }
    fun go(index: Int) {
        screen = if (allowed(index)) index else 0
        menu = false
        cart = false
    }
    BackHandler(screen != 0 || cart) { go(0) }
    Surface(Modifier.fillMaxSize()) {
        if (s == null)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (vm.loadFailed) Column(Modifier.widthIn(max = 420.dp).padding(20.dp), verticalArrangement = gap) {
                    Title("Data belum dapat dibuka")
                    Text("Jangan hapus aplikasi atau data. Periksa ruang penyimpanan, lalu coba lagi. Jika gagal, hubungi pemilik sebelum pemulihan.")
                    Action("Coba lagi") { vm.load() }
                } else CircularProgressIndicator()
            }
        else if (s.requiresOnboarding()) OwnerOnboarding(s, vm)
        else if (s.staff.isNotEmpty() && s.staff.none { it.name == vm.user && it.enabled }) {
            LaunchedEffect(Unit) {
                go(0)
                payment = ""
            }
            SignIn(s, vm)
        } else if (!allowed(screen)) {
            LaunchedEffect(screen) { go(0) }
        } else
            BoxWithConstraints(Modifier.safeDrawingPadding().imePadding()) {
                var collapsed by rememberSaveable { mutableStateOf(false) }
                val layout =
                    tabletLayout(maxWidth.value.toInt(), LocalDensity.current.fontScale, collapsed)
                val wide = layout.dual
                val fullNav = layout.labels
                val warnings = s.expiryWarnings()
                val expiring = warnings.size
                val expiringProducts = warnings.count(s::inCatalog)
                var opening by remember { mutableStateOf(false) }
                fun checkout() {
                    if (s.has("Shift") && s.activeShift == null) opening = true
                    else payment = "Pilih metode"
                }
                if (opening)
                    Popup("Buka shift", { opening = false }) {
                        var input by remember { mutableStateOf("") }
                        Field("Modal awal", input, rupiah = true) { input = it }
                        Action("Buka shift", input.toLongOrNull() != null) {
                            vm.edit({ opening = false }) { it.startShift(vm.actor, input.toLong()) }
                        }
                    }
                val sidebar: @Composable (Boolean) -> Unit = { labels ->
                    Column(
                        Modifier.width(if (labels) 185.dp else 74.dp)
                            .fillMaxHeight()
                            .background(Color(0xfff4f7f5))
                            .verticalScroll(rememberScrollState())
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (labels) "ombra." else "O",
                            Modifier.padding(9.dp),
                            forest,
                            28.sp,
                            fontWeight = FontWeight.Black,
                        )
                        val sections =
                            listOf(
                                "Transaksi" to listOf(0, 12, 11, 1, 2),
                                "Operasional" to listOf(8, 10),
                                "Manajemen" to listOf(3, 4, 5, 9),
                                "Analisis" to listOf(6, 7),
                            )
                        var folded by rememberSaveable { mutableStateOf(true) }
                        sections.forEach { (label, entries) ->
                            val visible = entries.filter { allowed(it) }
                            val foldable = labels && label == "Manajemen"
                            if (visible.isNotEmpty()) {
                                if (!labels) HorizontalDivider()
                                else if (foldable)
                                    TextButton({ folded = !folded }) {
                                        Text(label, Modifier.weight(1f))
                                        Text(if (folded) "+" else "−")
                                    }
                                else
                                    Text(
                                        label.uppercase(),
                                        Modifier.padding(start = 9.dp, top = 8.dp),
                                        color = muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                            }
                            if (!foldable || !folded)
                                visible.forEach { i ->
                                    val name = screens[i]
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .heightIn(min = 54.dp)
                                            .background(
                                                if (i == screen) Color(0xffd6eee3)
                                                else Color.Transparent,
                                                round,
                                            )
                                            .selectable(i == screen) { go(i) }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        val tint = if (i == screen) green else muted
                                        val icon = icons[i]
                                        val drawable = navDrawables[i]
                                        val description = if (labels) null else name
                                        val iconTint =
                                            if (i == 4 && expiring > 0)
                                                MaterialTheme.colorScheme.error
                                            else tint
                                        if (drawable != null)
                                            Icon(
                                                androidx.compose.ui.res.painterResource(drawable),
                                                description,
                                                Modifier.size(21.dp),
                                                tint = iconTint,
                                            )
                                        else if (icon != null)
                                            Icon(
                                                icon,
                                                description,
                                                Modifier.size(21.dp),
                                                tint = iconTint,
                                            )
                                        else
                                            Canvas(
                                                Modifier.size(21.dp).semantics {
                                                    if (!labels) contentDescription = name
                                                }
                                            ) {
                                                listOf(.42f, .88f, .64f).forEachIndexed {
                                                    column,
                                                    height ->
                                                    drawRect(
                                                        tint,
                                                        topLeft =
                                                            androidx.compose.ui.geometry.Offset(
                                                                size.width * (.06f + .32f * column),
                                                                size.height * (.94f - height),
                                                            ),
                                                        size =
                                                            androidx.compose.ui.geometry.Size(
                                                                size.width * .23f,
                                                                size.height * height,
                                                            ),
                                                    )
                                                }
                                            }
                                        if (labels)
                                            Text(
                                                name,
                                                Modifier.weight(1f),
                                                if (i == screen) forest else ink,
                                                14.sp,
                                                fontWeight =
                                                    if (i == screen) FontWeight.Bold
                                                    else FontWeight.Medium,
                                            )
                                        if (labels && i == 4 && expiring > 0)
                                            Text(
                                                expiring.toString(),
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        if (labels && i == 1 && s.open.isNotEmpty())
                                            Text(
                                                s.open.size.toString(),
                                                color = green,
                                                fontWeight = FontWeight.Bold,
                                            )
                                    }
                                }
                        }
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    if (wide) {
                        sidebar(fullNav)
                        VerticalDivider()
                    }
                    Column(
                        Modifier.weight(1f).padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = gap,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val canExpand =
                                tabletLayout(
                                        this@BoxWithConstraints.maxWidth.value.toInt(),
                                        LocalDensity.current.fontScale,
                                        false,
                                    )
                                    .labels
                            IconButton({ if (canExpand) collapsed = !collapsed else menu = true }) {
                                Icon(Icons.Default.Menu, "Menu")
                            }
                            Column(Modifier.weight(1f)) {
                                Title(if (cart && !wide) "Keranjang" else screens[screen])
                                if (s.inactiveOutlets.isNotEmpty())
                                    Text(s.outletLabel, color = muted, fontSize = 13.sp)
                            }
                            if (wide && screen == 0 && s.has("Shift") && s.activeShift == null)
                                TextButton({ opening = true }) { Text("Buka shift") }
                            if (s.staff.isNotEmpty())
                                TextButton({ vm.logout() }) {
                                    Text(
                                        if (wide) "${vm.actor.take(12)} · Kunci" else "Kunci",
                                        maxLines = 1,
                                    )
                                }
                            if (screen == 0 && wide && !fullNav && s.open.isNotEmpty())
                                TextButton({ go(1) }) { Text("Bill (${s.open.size})") }
                        }
                        if (!wide && screen == 0 && s.has("Shift") && s.activeShift == null)
                            OutlinedButton(
                                { opening = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = round,
                            ) {
                                Text("Buka shift")
                            }
                        if (screen == 0 && vm.manager && expiringProducts > 0)
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = round,
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().clickable { go(4) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "$expiringProducts produk mendekati atau melewati kedaluwarsa",
                                        Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        "Periksa inventori",
                                    )
                                }
                            }
                        when (screen) {
                            0 ->
                                if (cart && !wide) {
                                    TextButton({ cart = false }) { Text("Kembali ke produk") }
                                    Cart(s, vm, ::checkout)
                                } else {
                                    Catalog(s, vm) { go(3) }
                                    if (!wide)
                                        Action(
                                            "Keranjang (${s.draft.lines.sumOf { it.qty }})   ${money(s.draft.total)}"
                                        ) {
                                            cart = true
                                        }
                                }
                            1,
                            2 ->
                                key(screen) {
                                    Orders(s, vm, screen == 1) { payNow ->
                                        go(0)
                                        cart = !wide
                                        if (payNow) checkout()
                                    }
                                }
                            3 -> Products(s, vm)
                            4 -> Inventory(s, vm)
                            5 -> Expenses(s, vm)
                            6 -> Reports(s, vm) { go(1) }
                            7 -> Settings(s, vm)
                            8 -> Shifts(s, vm)
                            9 -> Team(s, vm)
                            10 -> Customers(s, vm) { go(0) }
                            11 -> Kitchen(s, vm)
                            12 -> TablesScreen(s, vm) { go(0) }
                        }
                    }
                    if (wide && screen == 0) {
                        VerticalDivider()
                        Column(
                            Modifier.width(layout.cartWidth.dp).padding(16.dp),
                            verticalArrangement = gap,
                        ) {
                            Title(
                                if (s.open.any { it.id == s.draft.id }) "Bill #${s.draft.number}"
                                else "Pesanan Baru"
                            )
                            Cart(s, vm, ::checkout)
                        }
                    }
                }
                if (menu) Dialog({ menu = false }) { sidebar(true) }
                if (payment.isNotEmpty())
                    Payment(s, vm, payment) {
                        payment = it
                        if (vm.receipt != null) cart = false
                    }
                vm.receipt?.let { b -> ReceiptSummary(s, b, vm) }
            }
    }
    if (vm.message.isNotEmpty())
        AlertDialog(
            onDismissRequest = { vm.message = "" },
            text = { Text(vm.message) },
            confirmButton = {
                TextButton({
                    vm.message = ""
                    if (s == null) vm.load()
                }) {
                    Text(if (s == null) "Coba lagi" else "OK")
                }
            },
        )
}

@Composable
fun ColumnScope.Catalog(s: Store, vm: Register, manage: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val categories = remember(s.items, s.shop.groups, s.rules.features) { s.catalogCategories() }
    var selected by rememberSaveable { mutableStateOf("Semua") }
    var quick by rememberSaveable { mutableStateOf("Semua menu") }
    var configuring by remember { mutableStateOf<Item?>(null) }
    val group = selected.takeIf { it in categories } ?: "Semua"
    val barcode = s.has("Barcode")
    var showHelp by rememberSaveable { mutableStateOf(false) }
    Field(
        if (barcode) "Cari atau pindai barcode" else "Cari produk",
        query,
        help = if (barcode) ({ showHelp = true }) else null,
    ) { query = it }
    if (showHelp) Popup("Cara pakai barcode", { showHelp = false }) {
        Text("Gunakan untuk barang kemasan seperti air mineral. Untuk kopi racikan, cukup ketuk nama menu.")
        Text("1. Di Produk, masukkan kode unik dari kemasan ke kolom Barcode lalu simpan.")
        Text("2. Di Kasir, ketuk kolom pencarian. Pindai dengan pemindai mode keyboard atau ketik kode lengkap, termasuk nol di depan.")
        Text("3. Periksa nama dan harga, lalu ketuk produk untuk menambahkannya ke pesanan.")
        Text("Pemindaian lewat kamera belum tersedia.", color = muted)
        Action("Mengerti") { showHelp = false }
    }
    val scanned = s.scanProduct(query)
    if (s.draft.splitPricing != null) Text("Bayar atau tutup tagihan split sebelum menambah produk.", color = muted)
    Options(listOf("Semua menu", "Favorit", "Terlaris 30 hari"), quick) { quick = it }
    CategoryBar(categories, group) { selected = it }
    val today = java.time.LocalDate.now()
    val rank = if (quick == "Terlaris 30 hari") remember(s.history, today) { s.bestSellerUnits(today) } else emptyMap()
    val found = if (scanned != null) listOf(scanned) else s.filteredCatalog(group, query, quick, rank)
    val scroll = rememberLazyListState()
    LaunchedEffect(query, group, quick) { scroll.scrollToItem(0) }
    LazyColumn(Modifier.weight(1f), state = scroll) {
        if (found.isEmpty())
            item {
                if (vm.manager && s.items.none(s::inCatalog))
                    Action("Tambah produk", onClick = manage)
                else
                    Column {
                        Text(if (barcode && query.isNotBlank()) "Produk tidak ditemukan. Periksa nama atau kode lengkap." else "Produk tidak ditemukan", color = muted)
                        TextButton({
                            query = ""
                            selected = "Semua"
                            quick = "Semua menu"
                        }) {
                            Text("Reset filter")
                        }
                    }
            }
        items(found, key = { it.id }) { p ->
            val count = s.draft.lines.filter { it.id == p.id }.sumOf { it.qty }
            val available = s.available(p)
            val enabled = available && s.draft.splitPricing == null
            val status = if (available) null else when {
                s.saleIssue(p)?.contains("kedaluwarsa") == true -> "Kedaluwarsa"
                s.saleIssue(p) != null -> "Nonaktif"
                else -> "Habis"
            }
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 68.dp)
                    .background(if (count > 0) mint else Color.White, round)
                    .clickable(enabled = enabled) {
                        if (p.modifierGroups.isNotEmpty()) configuring = p
                        else vm.edit({ if (scanned != null) query = "" }) { it.add(p) }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        p.name,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) ink else muted,
                    )
                    Text(
                        listOfNotNull(p.group, if (p.favorite) "Favorit" else null,
                            if (quick == "Terlaris 30 hari") "${rank[p.id] ?: 0L} terjual" else null,
                            status).joinToString(" · "),
                        color = if (enabled) muted else MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                    )
                }
                if (count > 0) Text("×$count", color = green)
                Text(money(p.price), fontWeight = FontWeight.SemiBold,
                    color = if (enabled) ink else muted)
                Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    if (enabled) Icon(
                        Icons.Default.Add,
                        "Tambah ${p.name}",
                        Modifier.fillMaxSize().background(if (count > 0) green else mint, round).padding(6.dp),
                        tint = if (count > 0) Color.White else green,
                    )
                }
            }
            HorizontalDivider()
        }
    }

    configuring?.let { product ->
        ModifierPicker(s, product, dismiss = { configuring = null }) { selected, note ->
            vm.edit({ configuring = null; if (scanned != null) query = "" }) {
                it.add(product, selected, note)
            }
        }
    }
}
