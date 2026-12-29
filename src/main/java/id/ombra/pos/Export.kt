package id.ombra.pos

import android.content.Intent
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
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.*

@Composable
fun Reports(s: Store, vm: Register) {
    val today = LocalDate.now()
    var period by rememberSaveable { mutableStateOf("Hari ini") }
    var start by rememberSaveable { mutableStateOf(today.toString()) }
    var end by rememberSaveable { mutableStateOf(today.toString()) }
    val valid =
        runCatching { !LocalDate.parse(start).isAfter(LocalDate.parse(end)) }.getOrDefault(false)
    val book = remember(s, start, end) { report(s, start, end) }
    val context = LocalContext.current
    fun export(ext: String) =
        vm.task {
            val file =
                withContext(Dispatchers.IO) {
                    val folder = File(context.cacheDir, "reports").apply { mkdirs() }
                    File(folder, "Ombra-$start-$end.$ext").apply {
                        outputStream().use {
                            if (ext == "pdf") pdf(book, s.shop.name, it) else excel(book, it)
                        }
                    }
                }
            val uri = FileProvider.getUriForFile(context, "id.ombra.pos.files", file)
            val share =
                Intent(Intent.ACTION_SEND).apply {
                    type = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            context.startActivity(Intent.createChooser(share, "Bagikan laporan"))
        }
    @Composable
    fun Save(ext: String, mime: String) {
        val save =
            rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(mime)) { uri ->
                if (uri != null)
                    vm.task {
                        withContext(Dispatchers.IO) {
                            checkNotNull(context.contentResolver.openOutputStream(uri)).use {
                                if (ext == "pdf") pdf(book, s.shop.name, it) else excel(book, it)
                            }
                        }
                        vm.message = "Laporan tersimpan"
                    }
            }
        Row {
            TextButton({ save.launch("Ombra-$start-$end.$ext") }) {
                Text("Simpan ${ext.uppercase()}")
            }
            TextButton({ export(ext) }) { Text("Bagikan ${ext.uppercase()}") }
        }
    }
    LazyColumn(verticalArrangement = gap) {
        item {
            Options(
                listOf(
                    "Hari ini",
                    "Kemarin",
                    "7 hari",
                    "Minggu ini",
                    "Bulan ini",
                    "Bulan lalu",
                    "Khusus",
                ),
                period,
            ) {
                period = it
                val month = today.withDayOfMonth(1)
                start =
                    when (it) {
                        "Kemarin" -> today.minusDays(1)
                        "7 hari" -> today.minusDays(6)
                        "Minggu ini" -> today.minusDays(today.dayOfWeek.value - 1L)
                        "Bulan ini" -> month
                        "Bulan lalu" -> month.minusMonths(1)
                        else -> today
                    }.toString()
                end =
                    when (it) {
                        "Kemarin" -> start
                        "Bulan lalu" -> month.minusDays(1).toString()
                        else -> today.toString()
                    }
            }
            if (period == "Khusus") {
                Field("Dari YYYY-MM-DD", start) { start = it }
                Field("Sampai YYYY-MM-DD", end) { end = it }
            }
            if (valid) {
                Save("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                Save("pdf", "application/pdf")
            } else Text("Periksa rentang tanggal")
        }
        if (valid)
            book.forEach { (title, rows) ->
                item { Title(title, 18) }
                items(rows) { row ->
                    val last = row.last()
                    PairRow(
                        row.dropLast(1).joinToString(" · "),
                        if (last is Long) money(last) else last.toString(),
                    )
                    HorizontalDivider()
                }
            }
    }
}
