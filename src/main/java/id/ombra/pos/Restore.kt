package id.ombra.pos

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.io.InputStream
import javax.crypto.BadPaddingException
import kotlinx.coroutines.*

internal const val MAX_BACKUP_BYTES = 64 * 1024 * 1024

internal fun InputStream.readBackup(): ByteArray {
    val buffer = java.io.ByteArrayOutputStream()
    val block = ByteArray(8192)
    while (true) {
        val n = read(block)
        if (n < 0) break
        require(buffer.size() + n <= MAX_BACKUP_BYTES) { "File melebihi batas pemulihan 64 MB." }
        buffer.write(block, 0, n)
    }
    require(buffer.size() > 0) { "File kosong (0 byte). Pilih cadangan lain atau buat ulang di aplikasi asal." }
    require(buffer.size() > 44) { "File tidak lengkap. Pilih file .ombra asli." }
    return buffer.toByteArray()
}

internal fun Store.backupSummary() =
    "$outletLabel · ${items.size} produk/bahan · ${customers.size} pelanggan · ${history.size} transaksi · ${open.size} Open Bill"

internal fun Store.hasBusinessData(): Boolean =
    items.isNotEmpty() || customers.isNotEmpty() || history.isNotEmpty() || open.isNotEmpty() ||
        draft.lines.isNotEmpty() || expenses.isNotEmpty() || changes.isNotEmpty() ||
        wallet.isNotEmpty() || shifts.isNotEmpty() || inactiveOutlets.any { it.hasBusinessData() }

internal fun Store.restoreBlock(incoming: Store): String? = when {
    incoming.requiresOnboarding() -> "Cadangan kosong. Pilih file dari aplikasi yang berisi data."
    !incoming.hasBusinessData() && hasBusinessData() ->
        "Cadangan hanya berisi konfigurasi. Data usaha di perangkat ini tetap disimpan."
    inactiveOutlets.isNotEmpty() && incoming.inactiveOutlets.isEmpty() ->
        "Cadangan satu outlet tidak dapat mengganti perangkat multi-outlet."
    else -> null
}

// Select the initial sign-in screen only. Keep all outlets, credentials and history.
internal fun Store.restoreAt(id: String): Store {
    if (id == outletId) return this
    require(activeShift == null) { "Outlet asal masih memiliki shift aktif." }
    val target = inactiveOutlets.single { it.outletId == id }
    return target.copy(inactiveOutlets = inactiveOutlets.filterNot { it.outletId == id } +
        copy(inactiveOutlets = emptyList()))
}

@Composable
fun RestoreButton(current: Store, vm: Register) {
    val context = LocalContext.current
    var file by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var snapshot by remember { mutableStateOf<Snapshot?>(null) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var requestSession by remember { mutableLongStateOf(vm.session) }
    fun clear() {
        file = null
        secret = ""
        snapshot = null
        error = ""
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && vm.owner && vm.session == requestSession) {
            clear()
            file = uri
            name = uri.lastPathSegment?.substringAfterLast('/') ?: "File terpilih"
        }
    }
    OutlinedButton({ requestSession = vm.session; picker.launch(arrayOf("*/*")) }, enabled = !busy) {
        Text("Pulihkan dari file .ombra")
    }
    val recovery = java.io.File(context.filesDir, "recovery.ombra")
    val local = Uri.fromFile(recovery)
    if (recovery.isFile && !current.requiresOnboarding()) {
        TextButton({
            clear()
            requestSession = vm.session
            file = local
            name = "Salinan sebelum pemulihan terakhir di aplikasi ini"
        }, enabled = !busy) { Text("Periksa data sebelum pemulihan terakhir") }
    }
    val uri = file ?: return
    LaunchedEffect(uri) {
        if (uri == local) return@LaunchedEffect
        val display = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull()
        }
        if (!display.isNullOrBlank()) name = display
    }
    val snap = snapshot
    Popup(if (snap == null) "Buka cadangan" else "Periksa isi cadangan", { if (!busy) clear() }) {
        Text(name, color = muted)
        if (snap == null) {
            Text(if (uri == local) "Gunakan sandi file yang dipakai saat pemulihan terakhir."
                 else "Masukkan frasa sandi yang digunakan saat membuat file ini.")
            Field("Frasa sandi cadangan", secret, secret = true) { if (!busy) secret = it }
            Action(if (busy) "Memeriksa file…" else "Periksa isi cadangan", !busy && secret.length >= 8) {
                busy = true
                error = ""
                val password = secret
                vm.task {
                    try {
                        val loaded = withContext(Dispatchers.IO) {
                            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBackup() }
                                ?: throw java.io.IOException()
                            try {
                                restore(bytes, password)
                            } catch (e: BadPaddingException) {
                                throw IllegalArgumentException("Sandi salah atau file berubah. Coba lagi dengan file asli.")
                            } catch (e: Exception) {
                                throw IllegalArgumentException("Isi cadangan tidak valid atau versi tidak didukung. Data aktif tidak berubah.")
                            }
                        }
                        if (vm.owner && vm.session == requestSession) snapshot = loaded
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: IllegalArgumentException) {
                        error = e.message.orEmpty()
                    } catch (e: Exception) {
                        error = "File tidak bisa dibaca. Salin file .ombra ke Unduhan di perangkat ini, lalu pilih kembali."
                    } finally { busy = false }
                }
            }
        } else {
            var selected by remember(snap) { mutableStateOf(snap.store.outletId) }
            val incoming = snap.store.restoreAt(selected)
            val block = current.restoreBlock(incoming)
            Text("${incoming.shop.name} · ${snap.time}")
            Text("Outlet aktif setelah pemulihan")
            Text(incoming.backupSummary(), color = green)
            if (incoming.inactiveOutlets.isNotEmpty()) {
                if (snap.store.activeShift != null)
                    Text("Outlet asal masih memiliki shift aktif. Tutup shift setelah masuk untuk berpindah outlet.")
                else if (incoming.items.isEmpty() && incoming.history.isEmpty())
                    Text("Outlet ini kosong. Periksa outlet lain di bawah.", color = MaterialTheme.colorScheme.error)
                Text("Outlet lain dalam file")
                incoming.inactiveOutlets.forEach { outlet ->
                    Text(outlet.backupSummary())
                    if (snap.store.activeShift == null)
                        OutlinedButton({ selected = outlet.outletId }, enabled = !busy) {
                            Text("Buka ${outlet.outletLabel} setelah pulih")
                        }
                }
            }
            if (!incoming.hasBusinessData()) Text("File ini hanya berisi konfigurasi, tanpa data usaha.",
                color = MaterialTheme.colorScheme.error)
            if (block != null) Text(block, color = MaterialTheme.colorScheme.error)
            else {
                Text("Seluruh data lokal akan diganti. Gunakan PIN dari cadangan untuk masuk kembali.")
                Action(if (busy) "Memulihkan…" else "Konfirmasi pemulihan", !busy) {
                    busy = true
                    error = ""
                    vm.task {
                        try {
                            vm.restoreSnapshot(current, incoming, secret, requestSession)
                            clear()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            error = "Pemulihan gagal. Periksa ruang penyimpanan dan sesi owner. Data aktif tidak diganti."
                        } finally { busy = false }
                    }
                }
            }
        }
        if (busy) LinearProgressIndicator()
        if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
        TextButton({ clear() }, enabled = !busy) { Text("Batal") }
    }
}
