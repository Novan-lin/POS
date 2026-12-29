package id.ombra.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel

val forest = Color(0xff103e32)
val green = Color(0xff087e5b)
val mint = Color(0xffe6f5ee)
val ink = Color(0xff17221d)
val muted = Color(0xff596760)
val round = RoundedCornerShape(12.dp)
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
    )
val icons =
    listOf(
        Icons.Default.ShoppingCart,
        Icons.Default.DateRange,
        Icons.Default.List,
        Icons.Default.AddCircle,
        Icons.Default.Check,
        Icons.Default.Edit,
        Icons.Default.Info,
        Icons.Default.Settings,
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
                        bodyLarge = t.bodyLarge.copy(fontFamily = font),
                        bodyMedium = t.bodyMedium.copy(fontFamily = font),
                        labelLarge = t.labelLarge.copy(fontFamily = font),
                    ),
            ) {
                App(viewModel())
            }
        }
    }
}

@Composable
fun Title(value: String, size: Int = 22) {
    Text(value, fontSize = size.sp, fontWeight = FontWeight.Bold, lineHeight = (size + 6).sp)
}

@Composable
fun Action(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled, shape = round) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
            FilterChip(
                it == selected,
                { select(it) },
                { Text(it) },
                shape = RoundedCornerShape(24.dp),
                colors =
                    FilterChipDefaults.filterChipColors(
                        selectedContainerColor = green,
                        selectedLabelColor = Color.White,
                    ),
            )
        }
    }
}

@Composable
fun Popup(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(close) {
        Surface(shape = RoundedCornerShape(20.dp)) {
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
    ) {
        Text(left, Modifier.weight(1f))
        Text(right, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun App(vm: Register) {
    val s = vm.data
    var screen by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var cart by rememberSaveable { mutableStateOf(false) }
    var payment by rememberSaveable { mutableStateOf("") }
    fun go(index: Int) {
        screen = index
        menu = false
        cart = false
    }
    BackHandler(screen != 0 || cart) { go(0) }
    Surface(Modifier.fillMaxSize()) {
        if (s == null)
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        else
            BoxWithConstraints(Modifier.safeDrawingPadding().imePadding()) {
                val wide = maxWidth >= 840.dp
                val fullNav = maxWidth >= 1090.dp
                val sidebar: @Composable (Boolean) -> Unit = { labels ->
                    Column(
                        Modifier.width(if (labels) 185.dp else 74.dp)
                            .fillMaxHeight()
                            .background(forest)
                            .verticalScroll(rememberScrollState())
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            if (labels) "ombra." else "o.",
                            Modifier.padding(9.dp),
                            Color.White,
                            30.sp,
                            fontWeight = FontWeight.Black,
                        )
                        screens.forEachIndexed { i, name ->
                            if (i == 3 || i == 7)
                                HorizontalDivider(color = Color.White.copy(alpha = .2f))
                            Row(
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .background(if (i == screen) green else forest, round)
                                    .clickable { go(i) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(icons[i], name, tint = Color.White)
                                if (labels) Text(name, Modifier.weight(1f), Color.White, 14.sp)
                                if (i == 1 && s.open.isNotEmpty())
                                    Text(
                                        s.open.size.toString(),
                                        color = mint,
                                        fontWeight = FontWeight.Bold,
                                    )
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    if (wide) sidebar(fullNav)
                    Column(
                        Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = gap,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!wide)
                                IconButton({ menu = true }) { Icon(Icons.Default.Menu, "Menu") }
                            Title(if (cart && !wide) "Keranjang" else screens[screen])
                        }
                        when (screen) {
                            0 ->
                                if (cart && !wide) {
                                    TextButton({ cart = false }) { Text("Kembali ke produk") }
                                    Cart(s, vm) { payment = "Pilih metode" }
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
                                Orders(s, vm, screen == 1) {
                                    go(0)
                                    cart = !wide
                                }
                            3 -> Products(s, vm)
                            4 -> Inventory(s, vm)
                            5 -> Expenses(s, vm)
                            6 -> Reports(s, vm)
                            7 -> Settings(s, vm)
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
                            Cart(s, vm) { payment = "Pilih metode" }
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
                        PrintButton(vm, s.shop, b)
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
    Options(listOf("Semua") + s.shop.groups, group) { group = it }
    val found =
        s.items.filter {
            it.active && (group == "Semua" || it.group == group) && it.name.contains(query, true)
        }
    LazyColumn(Modifier.weight(1f)) {
        if (found.isEmpty())
            item {
                if (s.items.none { it.active }) Action("Tambah produk", onClick = manage)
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
                    if (p.parts.isNotEmpty()) Text("Paket", color = green, fontSize = 13.sp)
                }
                if (count > 0) Text("×$count", color = green)
                Text(money(p.price))
                if (enabled) Icon(Icons.Default.AddCircle, "Tambah ${p.name}", tint = green)
                else Text("Habis", color = muted, fontSize = 13.sp)
            }
            HorizontalDivider()
        }
    }
}
