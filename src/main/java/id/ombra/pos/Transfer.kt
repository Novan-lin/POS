package id.ombra.pos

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
import kotlinx.coroutines.*

@Composable
fun Transfer(vm: Register, s: Store, client: Boolean) {
    val resolver = LocalContext.current.contentResolver
    var show by remember { mutableStateOf(false) }
    var template by remember { mutableStateOf(false) }
    val save =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri
            ->
            if (uri != null)
                vm.task {
                    withContext(Dispatchers.IO) {
                        requireNotNull(resolver.openOutputStream(uri)).bufferedWriter().use { out ->
                            out.appendLine(if (client) header(true) else catalogHeader)
                            if (!template && !client)
                                s.items.forEach { out.appendLine(catalogRow(it)) }
                        }
                    }
                    vm.message = "CSV tersimpan"
                }
        }
    val read =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                vm.task {
                    val updated =
                        withContext(Dispatchers.IO) {
                            val lines =
                                requireNotNull(resolver.openInputStream(uri))
                                    .use { input ->
                                        val buffer = ByteArray(4096)
                                        val output = java.io.ByteArrayOutputStream()
                                        while (true) {
                                            val n = input.read(buffer)
                                            if (n < 0) break
                                            require(output.size() + n <= 4 * 1024 * 1024) {
                                                "CSV maksimum 4 MB"
                                            }
                                            output.write(buffer, 0, n)
                                        }
                                        output
                                            .toString("UTF-8")
                                            .trimEnd('\r', '\n')
                                            .lineSequence()
                                            .take(2002)
                                            .toList()
                                    }
                                    .also { require(it.size <= 2001) }
                            s.importCsv(client, lines)
                        }
                    vm.edit({
                        show = false
                        vm.message = "Impor selesai"
                    }) {
                        require(it == s)
                        updated
                    }
                }
        }
    TextButton({ show = true }) { Text("CSV") }
    if (show)
        Popup("Transfer CSV", { show = false }) {
            Text("Gunakan pemisah titik koma. Maksimal 2.000 baris. Impor hanya menambah data.")
            Text(
                if (client) "Member 1 atau 0. Simpan telepon sebagai teks."
                else
                    "Harga rupiah. Templat lengkap mencakup stok, barcode, resep, paket, pajak, grosir dan tanggal kedaluwarsa. Referensi resep/paket memakai ID produk. Templat lama tetap diterima."
            )
            OutlinedButton({
                template = true
                save.launch(if (client) "pelanggan.csv" else "produk.csv")
            }) {
                Text("Unduh templat")
            }
            if (!client)
                OutlinedButton({
                    template = false
                    save.launch("katalog.csv")
                }) {
                    Text("Ekspor katalog")
                }
            Action("Impor CSV") { read.launch(arrayOf("*/*")) }
        }
}
