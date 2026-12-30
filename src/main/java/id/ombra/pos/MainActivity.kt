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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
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
        Icons.Default.MoreVert,
        Icons.Default.Place,
    )

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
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
                App(viewModel())
            }
        }
    }
}

@Composable
fun Title(value: String, size: Int = 22) {
    Text(value, Modifier.semantics { heading() }, fontSize = size.sp, fontWeight = FontWeight.Bold, lineHeight = (size + 6).sp)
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
    update: (String) -> Unit,
) {
    OutlinedTextField(
        value,
        {
            if (
                it.length <= (if (numeric) 12 else 120) &&
                    (!numeric || it.all { c -> c in '0'..'9' })
            )
                update(it)
        },
        Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(label) },
        leadingIcon =
            when (label) {
                "Cari produk" -> {
                    { Icon(Icons.Default.Search, null) }
                }
                "Nama pelanggan" -> {
                    { Icon(Icons.Default.Person, null) }
                }
                else -> null
            },
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color(0xffcbd6d0)),
        shape = round,
        keyboardOptions =
            KeyboardOptions(
                keyboardType =
                    when {
                        numeric -> KeyboardType.Number
                        secret -> KeyboardType.Password
                        else -> KeyboardType.Text
                    }
            ),
        visualTransformation =
            if (secret) PasswordVisualTransformation() else VisualTransformation.None,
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
fun Popup(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 560.dp).fillMaxWidth(.94f), shape = RoundedCornerShape(20.dp)) {
            Column(
                Modifier.fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = gap,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { Title(title, 19) }
                    IconButton(close) { Icon(Icons.Default.Close, "Tutup") }
                }
                body()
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
        Text(right, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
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
                CircularProgressIndicator()
            }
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
                val wide = maxWidth >= 840.dp && LocalDensity.current.fontScale <= 1.25f
                var collapsed by rememberSaveable { mutableStateOf(false) }
                val expiring = s.expiryWarnings().size
                val fullNav = maxWidth >= 1090.dp && !collapsed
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
                            if (labels) "ombra." else "o.",
                            Modifier.padding(9.dp),
                            forest,
                            28.sp,
                            fontWeight = FontWeight.Black,
                        )
                        listOf(0, 12, 11, 1, 2, 8, 3, 4, 5, 10, 9, 6, 7)
                            .filter { allowed(it) }
                            .forEach { i ->
                                val name = screens[i]
                                if (i == 3 || i == 6)
                                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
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
                                    if (icon != null)
                                        Icon(
                                            icon,
                                            if (labels) null else if (i == 4 && expiring > 0) "$name, $expiring peringatan kedaluwarsa" else name,
                                            tint = if (i == 4 && expiring > 0) MaterialTheme.colorScheme.error else tint,
                                            modifier = Modifier.size(21.dp),
                                        )
                                    else
                                        Canvas(
                                            Modifier.size(21.dp).semantics {
                                                if (!labels) contentDescription = name
                                            }
                                        ) {
                                            listOf(.42f, .88f, .64f).forEachIndexed { column, height
                                                ->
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
                                        Text(expiring.toString(), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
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
                            if (!wide || this@BoxWithConstraints.maxWidth >= 1090.dp)
                                IconButton({ if (wide) collapsed = !collapsed else menu = true }) {
                                    Icon(Icons.Default.Menu, "Menu")
                                }
                            Column(Modifier.weight(1f)) {
                                Title(if (cart && !wide) "Keranjang" else screens[screen])
                                if (s.inactiveOutlets.isNotEmpty()) Text(s.outletLabel, color = muted, fontSize = 13.sp)
                            }
                            if (wide && screen == 0 && s.has("Shift") && s.activeShift == null)
                                TextButton({ go(8) }) { Text("Buka shift") }
                            if (s.staff.isNotEmpty())
                                TextButton({ vm.logout() }) { Text(if (wide) "${vm.actor.take(12)} · Kunci" else "Kunci", maxLines = 1) }
                            if (screen == 0 && wide && !fullNav && s.open.isNotEmpty())
                                TextButton({ go(1) }) { Text("Bill (${s.open.size})") }
                        }
                        if (!wide && screen == 0 && s.has("Shift") && s.activeShift == null)
                            OutlinedButton({ go(8) }, modifier = Modifier.fillMaxWidth(), shape = round) { Text("Buka shift") }
                        if (screen == 0 && vm.manager && expiring > 0)
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = round) {
                                Row(Modifier.fillMaxWidth().clickable { go(4) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("$expiring produk / bahan mendekati atau melewati kedaluwarsa", Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Periksa inventori")
                                }
                            }
                        when (screen) {
                            0 ->
                                if (cart && !wide) {
                                    TextButton({ cart = false }) { Text("Kembali ke produk") }
                                    Cart(s, vm) {
                                        if (s.has("Shift") && s.activeShift == null) go(8)
                                        else payment = "Pilih metode"
                                    }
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
                                    Orders(s, vm, screen == 1) {
                                        go(0)
                                        cart = !wide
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
                            Modifier.width(
                                    (this@BoxWithConstraints.maxWidth * .35f).coerceIn(
                                        330.dp,
                                        480.dp,
                                    )
                                )
                                .padding(16.dp),
                            verticalArrangement = gap,
                        ) {
                            Title(
                                if (s.open.any { it.id == s.draft.id }) "Bill #${s.draft.number}"
                                else "Pesanan Baru"
                            )
                            Cart(s, vm) {
                                if (s.has("Shift") && s.activeShift == null) go(8)
                                else payment = "Pilih metode"
                            }
                        }
                    }
                }
                if (menu) Dialog({ menu = false }) { sidebar(true) }
                if (payment.isNotEmpty())
                    Payment(s, vm, payment) {
                        payment = it
                        if (vm.receipt != null) cart = false
                    }
                vm.receipt?.let { b ->
                    Popup("Transaksi berhasil", { vm.receipt = null }) {
                        Detail(b)
                        PrintButton(vm, s.receiptShop(), b)
                        if (s.has("Dapur")) PrintButton(vm, s.receiptShop(), b, true)
                        if (s.has("Survei")) Survey(b, vm)
                        Action("Transaksi Baru") { vm.receipt = null }
                    }
                }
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
    var group by rememberSaveable { mutableStateOf("Semua") }
    Field("Cari produk", query) { query = it }
    s.scanProduct(query)?.let { p ->
        Button({ vm.edit({ query = "" }) { it.add(p) } }, enabled = s.available(p)) { Text("Tambah ${p.name}") }
    }
    Options(listOf("Semua") + s.shop.groups, group) { group = it }
    val found =
        s.items.filter {
            it.active &&
                it.unit.isEmpty() &&
                (s.has("Paket") || it.parts.isEmpty()) &&
                (group == "Semua" || it.group == group) &&
                (it.name.contains(query, true) || s.has("Barcode") && it.barcode == query)
        }
    val scroll = rememberLazyListState()
    LaunchedEffect(query, group) { scroll.scrollToItem(0) }
    LazyColumn(Modifier.weight(1f), state = scroll) {
        if (found.isEmpty())
            item {
                if (vm.manager && s.items.none { it.active && it.unit.isEmpty() })
                    Action("Tambah produk", onClick = manage)
                else
                    TextButton({
                        query = ""
                        group = "Semua"
                    }) {
                        Text("Produk tidak ditemukan. Hapus filter")
                    }
            }
        items(found, key = { it.id }) { p ->
            val count = s.draft.lines.filter { it.id == p.id }.sumOf { it.qty }
            val enabled = s.available(p)
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = 62.dp)
                    .background(if (count > 0) mint else Color.White, round)
                    .clickable(enabled = enabled) { vm.edit { it.add(p) } }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = gap,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        p.name,
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) ink else muted,
                    )
                    Text(p.group, color = muted, fontSize = 13.sp)
                }
                if (count > 0) Text("×$count", color = green)
                Text(money(p.price), fontWeight = FontWeight.SemiBold)
                if (enabled)
                    Icon(
                        Icons.Default.Add,
                        "Tambah ${p.name}",
                        Modifier.background(mint, round).padding(6.dp),
                        tint = green,
                    )
                else Text(s.saleIssue(p) ?: "Habis", Modifier.weight(1f), color = muted, fontSize = 13.sp)
            }
            HorizontalDivider()
        }
    }
}
