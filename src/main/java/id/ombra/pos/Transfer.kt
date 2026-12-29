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

fun header(client: Boolean) =
    if (client) "Nama;Telepon;Member" else "Nama;Kategori;Harga;Modal;Stok;Barcode"

fun safeCsv(t: String): String {
    val clean = t.replace(';', ',').replace('\n', ' ').replace('\r', ' ').replace('"', '\'')
    return if (clean.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'$clean" else clean
}

fun Store.importCsv(client: Boolean, lines: List<String>): Store {
    require(lines.size in 2..2001 && lines.first().removePrefix("\uFEFF") == header(client)) {
        "Gunakan templat dengan 1–2000 baris data"
    }
    return lines.drop(1).foldIndexed(this) { index, store, row ->
        val f = row.split(';').map { it.trim() }
        require(f.size == (if (client) 3 else 6) && f.all { it.length <= 120 }) {
            "Periksa baris ${index+2}"
        }
        if (client) {
            require(f[1].all(Char::isDigit) && f[2] in listOf("0", "1"))
            store.putClient(Customer(f[0], f[1], f[2] == "1"))
        } else {
            require(store.items.none { it.name.equals(f[0], true) && it.group == f[1] }) {
                "Produk sudah ada di baris ${index+2}"
            }
            store.put(
                Item(
                    f[0],
                    f[1],
                    f[2].toLong(),
                    f[3].takeIf { it != "" }?.toLong(),
                    f[4].takeIf { it != "" }?.toInt(),
                    barcode = f[5],
                )
            )
        }
    }
}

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
                            out.appendLine(header(client))
                            if (!template)
                                s.items
                                    .filter { it.unit.isEmpty() }
                                    .forEach { p ->
                                        out.appendLine(
                                            listOf(
                                                    p.name,
                                                    p.group,
                                                    p.price,
                                                    p.cost,
                                                    p.stock,
                                                    p.barcode,
                                                )
                                                .joinToString(";") {
                                                    safeCsv(it?.toString().orEmpty())
                                                }
                                        )
                                    }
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
                    "Harga dalam rupiah. Impor sebagai produk satuan. Resep dan paket tidak ikut diekspor."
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
