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

fun receiptText(shop: Shop, b: Bill?): String = buildString {
    fun line(value: String) {
        val safe = value.filter { it.code in 32..126 }
        safe.chunked(shop.width).forEach { appendLine(it) }
    }
    line(shop.name)
    line(shop.address)
    line("-".repeat(shop.width))
    if (b == null) line("Tes cetak Ombra POS")
    else {
        line("#${b.number} ${b.paid}")
        line(b.customer)
        line(if (b.takeaway) "Takeaway" else "Dine In")
        if (b.reversed.isNotBlank()) line("REFUND ${b.reversed}")
        b.lines.forEach {
            line(it.name)
            line("${it.qty} x ${money(it.price)} = ${money(it.amount)}")
        }
        line(b.note)
        line("-".repeat(shop.width))
        line("Total ${b.method} ${money(b.total)}")
        if (b.method == "Cash") {
            line("Diterima ${money(b.received)}")
            line("Kembali ${money(b.received-b.total)}")
        }
    }
    line(shop.footer)
    append("\n\n\n")
}

@Suppress("MissingPermission")
@Composable
fun PrintButton(vm: Register, shop: Shop, b: Bill?) {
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
                            socket.outputStream.write(
                                byteArrayOf(27, 64) + receiptText(shop, b).toByteArray()
                            )
                            socket.outputStream.flush()
                        }
                    }
                    vm.message = "Struk dikirim"
                } catch (e: Exception) {
                    vm.message =
                        if (b == null) "Periksa printer dan izin Bluetooth"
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
        Text(if (b == null) "Cetak uji" else "Cetak Struk")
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
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = gap) {
        Title("Profil dan struk", 18)
        Field("Nama usaha", name) { name = it }
        Field("Alamat", address) { address = it }
        Field("Penutup struk", footer) { footer = it }
        Action("Simpan profil", name.isNotBlank()) {
            vm.edit({ vm.message = "Profil tersimpan" }) {
                it.copy(shop = it.shop.copy(name = name, address = address, footer = footer))
            }
        }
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
        Options(listOf("58 mm", "80 mm"), if (shop.width == 32) "58 mm" else "80 mm") { mode ->
            vm.edit { it.copy(shop = it.shop.copy(width = if (mode == "58 mm") 32 else 48)) }
        }
        PrintButton(vm, shop, null)
        BackupControls(s, vm)
    }
}

@Composable
fun BackupControls(s: Store, vm: Register) {
    val c = LocalContext.current
    var password by remember { mutableStateOf("") }
    var snapshot by remember { mutableStateOf<Snapshot?>(null) }
    var status by remember { mutableStateOf(c.prefs().getString("last", "Belum ada")) }
    var daily by remember { mutableStateOf(c.prefs().contains("folder")) }
    val save =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { uri ->
            if (uri != null)
                vm.task {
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
                    withContext(Dispatchers.IO) { c.schedule(uri, password) }
                    daily = true
                }
        }
    val open =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                vm.task {
                    try {
                        snapshot =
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
        "Simpan sandi terpisah dan pilih lokasi di luar tablet. Sandi diperlukan untuk memulihkan data.",
        color = muted,
    )
    Action("Simpan cadangan", password.length >= 8) {
        save.launch("Ombra-${LocalDate.now()}.ombra")
    }
    OutlinedButton({ folder.launch(null) }, enabled = password.length >= 8) {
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
    TextButton({ open.launch(arrayOf("*/*")) }, enabled = password.length >= 8) {
        Text("Pulihkan dari file")
    }
    snapshot?.let { snap ->
        Popup("Ganti seluruh data?", { snapshot = null }) {
            Text(
                "Cadangan ${snap.time} · ${snap.store.shop.name} · ${snap.store.open.size} Open Bill. Data saat ini akan diganti."
            )
            Action("Konfirmasi pemulihan") {
                vm.task {
                    withContext(Dispatchers.IO) {
                        File(c.filesDir, "recovery.ombra").writeBytes(backup(s, password))
                    }
                    vm.edit({
                        snapshot = null
                        vm.message = "Data dipulihkan"
                    }) {
                        check(it == s)
                        snap.store
                    }
                }
            }
        }
    }
}
