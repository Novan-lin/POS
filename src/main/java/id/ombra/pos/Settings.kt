package id.ombra.pos

import android.app.job.JobScheduler
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*

private const val CONNECT = "android.permission.BLUETOOTH_CONNECT"

private fun canPrint(c: Context) =
    Build.VERSION.SDK_INT < 31 ||
        c.checkSelfPermission(CONNECT) == PackageManager.PERMISSION_GRANTED

fun receiptText(shop: Shop, b: Bill?, kitchen: Boolean = false): String = buildString {
    fun line(value: String) {
        val safe = java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFKD).filter { it.code in 32..126 }
        safe.chunked(shop.width).forEach { appendLine(it) }
    }
    line(shop.name)
    if (!kitchen) line(shop.address) else line("TIKET DAPUR")
    line("-".repeat(shop.width))
    if (b == null) line("Tes cetak Ombra POS")
    else {
        line("#${b.number} ${b.paid.ifBlank{b.opened}}")
        if (b.queue > 0) line("Antrean ${b.ticket}")
        if (b.staff.isNotEmpty()) line("Kasir: ${b.staff}")
        if (b.table.isNotBlank()) line("Meja ${b.table}")
        line(b.customer)
        line(if (b.takeaway) "Takeaway" else "Dine In")
        if (b.reversed.isNotBlank()) line("REFUND ${b.reversed}")
        b.lines.forEach {
            if (kitchen) line("${it.qty} x ${it.name}")
            else if (shop.compact) line("${it.qty} x ${it.name} ${money(it.amount)}")
            else {
                line(it.name)
                line("${it.qty} x ${money(it.unitPrice)} = ${money(it.amount)}")
            }
            if (it.displayOption.isNotBlank()) line("  * ${it.displayOption}")
        }
        line(b.note)
        line("-".repeat(shop.width))
        if (kitchen) {
            append("\n\n\n")
            return@buildString
        }
        if (b.total != b.subtotal || b.tax > 0 || b.serviceFee > 0)
            b.breakdown().forEach { line("${it.first} ${money(it.second)}") }
        line("Total ${b.method} ${money(b.total)}")
        if (b.label.isNotBlank()) line(b.label)
        if (b.method == "Kasbon") {
            line("Dibayar ${money(b.collections.sumOf{it.amount})}")
            line("Sisa ${money(b.balance)}")
        }
        if (b.saldoUsed > 0L) {
            line("Saldo ${money(b.saldoUsed)}")
            if (b.method !in listOf("Saldo", "Kombinasi")) line("${b.method} ${money(b.total - b.saldoUsed)}")
        }
        if (b.method == "Kombinasi") {
            line("Cash ${money(b.cashPart)}")
            line("QRIS ${money(b.qrisPart)}")
        }
        if (b.method in listOf("Cash", "Kombinasi")) {
            line("Diterima ${money(b.received)}")
            line("Kembali tunai ${money(b.cashChange)}")
            if (b.changeSaved > 0L) line("Titipan ${money(b.changeSaved)}")
        }
    }
    line(shop.footer)
    append("\n\n\n")
}

fun receiptPayload(shop: Shop, bill: Bill?, kitchen: Boolean = false): ByteArray =
    byteArrayOf(27, 64) +
        (if (kitchen || shop.logo.isBlank()) byteArrayOf() else java.util.Base64.getDecoder().decode(shop.logo)) +
        receiptText(shop, bill, kitchen).toByteArray(Charsets.US_ASCII)

@Suppress("MissingPermission")
@Composable
fun PrintButton(vm: Register, shop: Shop, b: Bill?, kitchen: Boolean = false) {
    val c = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    OutlinedButton(
        {
            busy = true
            vm.task {
                try {
                    withContext(Dispatchers.IO) {
                        check(canPrint(c))
                        val device =
                            c.getSystemService(BluetoothManager::class.java)
                                .adapter
                                .getRemoteDevice(shop.printer)
                        val serial = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
                        device.createRfcommSocketToServiceRecord(serial).use { socket ->
                            socket.connect()
                            socket.outputStream.write(receiptPayload(shop, b, kitchen))
                            socket.outputStream.flush()
                        }
                    }
                    vm.message = "Struk dikirim"
                } catch (e: Exception) {
                    vm.message =
                        if (b == null || kitchen) "Periksa printer dan izin Bluetooth"
                        else
                            "Pembayaran tersimpan. Sambungkan printer di Pengaturan untuk mencetak ulang."
                } finally {
                    busy = false
                }
            }
        },
        Modifier.fillMaxWidth(),
        enabled = !busy,
    ) {
        Text(if (busy) "Mencetak…" else if (b == null) "Cetak uji" else if (kitchen) "Cetak tiket dapur" else "Cetak struk")
    }
}

@Suppress("MissingPermission")
@Composable
fun Settings(s: Store, vm: Register) {
    val c = LocalContext.current
    val shop = s.shop
    var name by remember(shop.name) { mutableStateOf(shop.name) }
    var address by remember(shop.address) { mutableStateOf(shop.address) }
    var footer by remember(shop.footer) { mutableStateOf(shop.footer) }
    var devices by remember { mutableStateOf(mapOf<String, String>()) }
    fun paired() =
        vm.task {
            devices =
                c.getSystemService(BluetoothManager::class.java)
                    .adapter
                    ?.bondedDevices
                    .orEmpty()
                    .associate { it.address to (it.name ?: it.address) }
            if (devices.isEmpty())
                vm.message = "Pasangkan printer lewat pengaturan Bluetooth Android dahulu."
        }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it) paired() else vm.message = "Izinkan akses Bluetooth untuk mencetak"
        }
    val sections =
        listOf(
            "Profil dan struk",
            "Outlet dan meja",
            "Fitur dan diskon",
            "Membership & Loyalitas",
            "Printer",
            "Cadangan data",
        )
    var section by rememberSaveable { mutableStateOf(sections.first()) }
    PickMenu(section, sections) { section = it }
    key(section) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = gap) {
            when (section) {
                "Outlet dan meja" -> {
                    OutletPanel(s, vm)
                    HorizontalDivider()
                    TableSettings(s, vm)
                }
                "Membership & Loyalitas" -> LoyaltySettings(s, vm)
                "Fitur dan diskon" -> {
                    Modules(s, vm)
                    if (s.has("Diskon")) DiscountSettings(s, vm)
                }
                "Profil dan struk" -> {
                    Title("Profil dan struk", 18)
                    Toggle("Ringkas struk", shop.compact) { v ->
                        vm.edit { it.copy(shop = it.shop.copy(compact = v)) }
                    }
                    Logo(shop, vm)
                    Field("Nama usaha", name) { name = it }
                    Field("Alamat", address) { address = it }
                    Field("Penutup struk", footer) { footer = it }
                    Action("Simpan profil", name.isNotBlank()) {
                        vm.edit({ vm.message = "Profil tersimpan" }) {
                            it.copy(
                                shop = it.shop.copy(name = name, address = address, footer = footer)
                            )
                        }
                    }
                }
                "Printer" -> {
                    Title("Printer Bluetooth", 18)
                    Text(shop.printer.ifEmpty { "Belum dipilih" })
                    TextButton({ if (canPrint(c)) paired() else permission.launch(CONNECT) }) {
                        Text("Pilih printer yang dipasangkan")
                    }
                    devices.forEach { (id, title) ->
                        TextButton({
                            vm.edit { it.copy(shop = it.shop.copy(printer = id)) }
                            devices = emptyMap()
                        }) {
                            Text("$title · $id")
                        }
                    }
                    Options(listOf("58 mm", "80 mm"), if (shop.width == 32) "58 mm" else "80 mm") {
                        mode ->
                        vm.edit {
                            it.copy(shop = it.shop.copy(width = if (mode == "58 mm") 32 else 48))
                        }
                    }
                    PrintButton(vm, s.receiptShop(), null)
                }
                "Cadangan data" -> BackupControls(s, vm)
            }
        }
    }
}

@Composable
fun BackupControls(s: Store, vm: Register) {
    val c = LocalContext.current
    var password by remember { mutableStateOf("") }
    var snapshot by remember { mutableStateOf<Snapshot?>(null) }
    var status by remember { mutableStateOf(c.prefs().getString("last", "Belum ada")) }
    var daily by remember { mutableStateOf(c.prefs().contains("folder")) }
    var requestSession by remember { mutableLongStateOf(vm.session) }
    val save =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            if (uri != null)
                vm.task {
                    require(vm.owner && vm.session == requestSession) { "Sesi pegawai berubah" }
                    withContext(Dispatchers.IO) {
                        val data = backup(s, password)
                        checkNotNull(c.contentResolver.openOutputStream(uri)).use { it.write(data) }
                    }
                    status = now()
                    c.prefs().edit().putString("last", status).apply()
                    vm.message = "Cadangan tersimpan"
                }
        }
    val folder =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri != null)
                vm.task {
                    require(vm.owner && vm.session == requestSession) { "Sesi pegawai berubah" }
                    withContext(Dispatchers.IO) { c.schedule(uri, password) }
                    daily = true
                }
        }
    val open =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                vm.task {
                    try {
                        require(vm.owner && vm.session == requestSession) { "Sesi pegawai berubah" }
                        val loaded =
                            withContext(Dispatchers.IO) {
                                val bytes =
                                    checkNotNull(c.contentResolver.openInputStream(uri)).use { input
                                        ->
                                        val buffer = java.io.ByteArrayOutputStream()
                                        val block = ByteArray(8192)
                                        while (true) {
                                            val n = input.read(block)
                                            if (n < 0) break
                                            check(buffer.size() + n <= 64 * 1024 * 1024)
                                            buffer.write(block, 0, n)
                                        }
                                        buffer.toByteArray()
                                    }
                                restore(bytes, password)
                            }
                        if (vm.owner && vm.session == requestSession) snapshot = loaded
                    } catch (e: Exception) {
                        vm.message = "Periksa sandi dan file cadangan. Data aktif tetap tersimpan."
                    }
                }
        }
    Title("Cadangan terenkripsi", 18)
    Text("Terakhir berhasil · $status")
    if (c.prefs().getBoolean("failure", false)) Text("Cadangan harian gagal. Periksa akses folder.")
    Field("Frasa sandi (minimal 8 karakter)", password, secret = true) { password = it }
    Text(
        "Cadangan mencakup semua outlet lokal. Simpan sandi terpisah dan pilih lokasi di luar tablet.",
        color = muted,
    )
    Action("Simpan cadangan", password.length >= 8) {
        requestSession = vm.session
        save.launch("Ombra-${LocalDate.now()}.ombra")
    }
    OutlinedButton({ requestSession = vm.session; folder.launch(null) }, enabled = password.length >= 8) {
        Text("Pilih folder cadangan harian")
    }
    if (daily)
        TextButton({
            c.getSystemService(JobScheduler::class.java).cancel(42)
            c.prefs().edit().remove("folder").remove("token").apply()
            daily = false
        }) {
            Text("Matikan cadangan harian")
        }
    TextButton({ requestSession = vm.session; open.launch(arrayOf("*/*")) }, enabled = password.length >= 8) {
        Text("Pulihkan dari file")
    }
    snapshot?.let { snap ->
        Popup("Ganti seluruh data?", { snapshot = null }) {
            Text(
                "Cadangan ${snap.time} · ${snap.store.shop.name} · ${snap.store.inactiveOutlets.size + 1} outlet. Seluruh data lokal saat ini akan diganti."
            )
            Action("Konfirmasi pemulihan") {
                val expected = requestSession
                vm.task {
                    require(vm.owner && vm.session == expected) { "Sesi pegawai berubah" }
                    require(
                        s.inactiveOutlets.isEmpty() || snap.store.inactiveOutlets.isNotEmpty()
                    ) {
                        "Cadangan satu outlet tidak dapat mengganti perangkat multi-outlet"
                    }
                    withContext(Dispatchers.IO) {
                        writeRecovery(File(c.filesDir, "recovery.ombra"), backup(s, password))
                    }
                    vm.edit({
                        snapshot = null
                        vm.logout()
                        vm.message = "Data dipulihkan"
                    }, expectedSession = expected) {
                        require(vm.owner && it == s) { "Data atau sesi berubah. Ulangi pemulihan." }
                        snap.store
                    }
                }
            }
        }
    }
}

@Composable
fun Logo(shop: Shop, vm: Register) {
    val resolver = LocalContext.current.contentResolver
    var requestSession by remember { mutableLongStateOf(vm.session) }
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null)
                vm.task {
                    val expected = requestSession
                    require(vm.owner && vm.session == expected) { "Sesi pegawai berubah" }
                    val code =
                        withContext(Dispatchers.IO) {
                            val opts =
                                android.graphics.BitmapFactory.Options().apply {
                                    inJustDecodeBounds = true
                                    inSampleSize = 1
                                }
                            resolver.openInputStream(uri)?.use {
                                android.graphics.BitmapFactory.decodeStream(it, null, opts)
                            }
                            require(opts.outWidth in 1..12000 && opts.outHeight in 1..12000) {
                                "Pilih gambar lebih kecil"
                            }
                            opts.inJustDecodeBounds = false
                            while (
                                maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 512
                            ) opts.inSampleSize *= 2
                            val img =
                                requireNotNull(
                                    resolver.openInputStream(uri)?.use {
                                        android.graphics.BitmapFactory.decodeStream(it, null, opts)
                                    }
                                )
                            val scale = minOf(192f / img.width, 112f / img.height)
                            val w = (img.width * scale).toInt().coerceAtLeast(1)
                            val h = (img.height * scale).toInt().coerceAtLeast(1)
                            val resized =
                                android.graphics.Bitmap.createScaledBitmap(img, w, h, true)
                            val stride = (w + 7) / 8
                            val bytes = ByteArray(stride * h)
                            for (y in 0 until h) for (x in 0 until w) {
                                val pixel = resized.getPixel(x, y)
                                if (
                                    android.graphics.Color.alpha(pixel) > 128 &&
                                        android.graphics.Color.luminance(pixel) < 0.5f
                                ) {
                                    val i = y * stride + x / 8
                                    bytes[i] = (bytes[i].toInt() or (128 shr (x % 8))).toByte()
                                }
                            }
                            android.util.Base64.encodeToString(
                                byteArrayOf(
                                    27,
                                    97,
                                    1,
                                    29,
                                    118,
                                    48,
                                    0,
                                    stride.toByte(),
                                    0,
                                    h.toByte(),
                                    0,
                                ) + bytes + byteArrayOf(10, 27, 97, 0),
                                2,
                            )
                        }
                    vm.edit(expectedSession = expected) {
                        require(vm.owner)
                        it.copy(shop = it.shop.copy(logo = code))
                    }
                }
        }
    Row {
        TextButton({ requestSession = vm.session; pick.launch("image/*") }) { Text("Pilih logo struk") }
        if (shop.logo != "")
            TextButton({ vm.edit { it.copy(shop = it.shop.copy(logo = "")) } }) {
                Text("Hapus logo")
            }
    }
}
