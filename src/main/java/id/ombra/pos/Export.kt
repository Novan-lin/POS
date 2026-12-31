package id.ombra.pos

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.*

@Composable
fun Reports(s: Store, vm: Register, showBills: () -> Unit) {
    val today = LocalDate.now()
    var period by rememberSaveable { mutableStateOf("Hari ini") }
    var start by rememberSaveable { mutableStateOf(today.toString()) }
    var end by rememberSaveable { mutableStateOf(today.toString()) }
    val valid =
        runCatching { !LocalDate.parse(start).isAfter(LocalDate.parse(end)) }.getOrDefault(false)
    val owner = vm.owner
    var retry by remember { mutableIntStateOf(0) }
    var book by remember(s, start, end, owner, retry) { mutableStateOf<Map<String, Rows>?>(null) }
    var reportError by remember(s, start, end, owner, retry) { mutableStateOf(false) }
    LaunchedEffect(s, start, end, owner, retry) {
        if (valid) {
            try {
                book = withContext(Dispatchers.Default) {
                    val active = report(s, start, end)
                    if (owner && s.inactiveOutlets.isNotEmpty())
                        active + ("Semua Outlet" to s.outletSummary(start, end))
                    else active
                }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { reportError = true }
        }
    }
    val readyBook = book
    val reportName = s.outletDisplayName().replace(Regex("[^A-Za-z0-9_-]"), "-").take(70)
    val context = LocalContext.current
    data class ExportRequest(val book: Map<String, Rows>, val name: String, val session: Long)
    var pendingExport by remember { mutableStateOf<ExportRequest?>(null) }
    fun export(ext: String) {
        val snapshot = readyBook ?: return
        val expected = vm.session
        vm.task {
            require(vm.manager && vm.session == expected) { "Sesi pegawai berubah" }
            val file =
                withContext(Dispatchers.IO) {
                    val folder = File(context.cacheDir, "reports").apply { mkdirs() }
                    File(folder, "$reportName-$start-$end.$ext").apply {
                        outputStream().use {
                            if (ext == "pdf") pdf(snapshot, s.outletDisplayName(), it)
                            else excel(snapshot, it)
                        }
                    }
                }
            require(vm.manager && vm.session == expected) { "Sesi pegawai berubah" }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val share =
                Intent(Intent.ACTION_SEND).apply {
                    type = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            context.startActivity(Intent.createChooser(share, "Bagikan laporan"))
        }
    }
    fun saveReport(ext: String, uri: android.net.Uri?) {
        val request = pendingExport
        pendingExport = null
        if (uri == null) return
        vm.task {
            require(request != null && vm.manager && vm.session == request.session) { "Periode atau sesi berubah. Ekspor ulang." }
            withContext(Dispatchers.IO) {
                checkNotNull(context.contentResolver.openOutputStream(uri)).use {
                    if (ext == "pdf") pdf(request.book, request.name, it) else excel(request.book, it)
                }
            }
            vm.message = "Laporan tersimpan"
        }
    }
    val pdfFile =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/pdf")
        ) {
            saveReport("pdf", it)
        }
    val excelFile =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            )
        ) {
            saveReport("xlsx", it)
        }
    var exporting by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var trend by remember { mutableStateOf("Harian") }
    var group by remember { mutableStateOf("Kasir") }
    var productView by remember { mutableStateOf("Detail Produk") }
    val tabs =
        listOf(
            "Ringkasan",
            "Transaksi",
            "Produk",
            "Pengeluaran",
            "Laba Rugi",
            "Tren",
            "Operasional",
        ) + if (vm.owner && s.inactiveOutlets.isNotEmpty()) listOf("Semua Outlet") else emptyList()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box {
            OutlinedButton({ choosing = true }, shape = round) {
                Icon(Icons.Default.DateRange, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(period)
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(choosing, { choosing = false }) {
                listOf(
                        "Hari ini",
                        "Kemarin",
                        "7 hari",
                        "Minggu ini",
                        "Bulan ini",
                        "Bulan lalu",
                        "Khusus",
                    )
                    .forEach { option ->
                        DropdownMenuItem(
                            { Text(option) },
                            onClick = {
                                choosing = false
                                period = option
                                val month = today.withDayOfMonth(1)
                                start =
                                    when (option) {
                                        "Kemarin" -> today.minusDays(1)
                                        "7 hari" -> today.minusDays(6)
                                        "Minggu ini" -> today.minusDays(today.dayOfWeek.value - 1L)
                                        "Bulan ini" -> month
                                        "Bulan lalu" -> month.minusMonths(1)
                                        else -> today
                                    }.toString()
                                end =
                                    when (option) {
                                        "Kemarin" -> start
                                        "Bulan lalu" -> month.minusDays(1).toString()
                                        else -> today.toString()
                                    }
                            },
                        )
                    }
            }
        }
        Spacer(Modifier.weight(1f))
        Box {
            Button({ exporting = true }, enabled = valid && readyBook != null, shape = round) {
                Text("Ekspor")
                Icon(Icons.Default.ArrowDropDown, null)
            }
            DropdownMenu(exporting, { exporting = false }) {
                listOf("xlsx", "pdf").forEach { ext ->
                    val format = if (ext == "xlsx") "Excel" else "PDF"
                    DropdownMenuItem(
                        { Text("Simpan $format") },
                        onClick = {
                            exporting = false
                            val name = "$reportName-$start-$end.$ext"
                            val snapshot = readyBook
                            if (snapshot != null) {
                                pendingExport = ExportRequest(snapshot, s.outletDisplayName(), vm.session)
                                if (ext == "pdf") pdfFile.launch(name) else excelFile.launch(name)
                            }
                        },
                    )
                    DropdownMenuItem(
                        { Text("Bagikan $format") },
                        onClick = {
                            exporting = false
                            export(ext)
                        },
                    )
                }
            }
        }
    }
    if (period == "Khusus") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = gap) {
            CalendarField("Dari", start, Modifier.weight(1f)) { start = it }
            CalendarField("Sampai", end, Modifier.weight(1f)) { end = it }
        }
    }
    if (!valid) {
        Text(
            "Pilih tanggal akhir setelah atau sama dengan tanggal awal.",
            color = MaterialTheme.colorScheme.error,
        )
        return
    }
    if (readyBook == null) {
        if (reportError) {
            Text("Laporan belum dapat dihitung. Periksa data atau pilih periode lain.", color = MaterialTheme.colorScheme.error)
            TextButton({ retry++ }) { Text("Coba lagi") }
        } else Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = gap, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(24.dp))
            Text("Menghitung laporan…", color = muted)
        }
        return
    }
    val reportBook = readyBook
    if (tab !in tabs.indices) { LaunchedEffect(tabs) { tab = 0 }; return }
    val scroll = rememberLazyListState()
    LaunchedEffect(tab, start, end, trend, group, productView) { scroll.scrollToItem(0) }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = gap,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            PickMenu("Laporan · ${tabs[tab]}", tabs) { tab = tabs.indexOf(it) }
        }
        if (tab == 6)
            Box(Modifier.weight(1f)) {
                PickMenu(
                    group,
                    listOf(
                        "Kasir",
                        "Arus pembayaran",
                        "Piutang",
                        "Saldo titipan",
                        "Survei",
                        "Bahan",
                        "Shift",
                    ),
                ) {
                    group = it
                }
            }
        else if (tab != 0) TextButton({ tab = 0 }) { Text("Ringkasan") }
    }
    val summary = reportBook.getValue("Ringkasan").associate { it[0] to it[1] }
    val payments = reportBook.getValue("Pembayaran")
    val transactions = reportBook.getValue("Transaksi")
    val income = reportBook.getValue("Laba Rugi")
    val dateRange =
        if (start == end) dateLabel(start) else dateLabel(start) + " – " + dateLabel(end)
    val compact =
        androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720 ||
            androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f
    LazyColumn(
        Modifier.fillMaxWidth(),
        state = scroll,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item { Text(dateRange, color = muted, fontSize = 14.sp) }
        when (tab) {
            0 -> {
                item {
                    Surface(shape = round, color = mint) {
                        val metrics = listOf("Penjualan bersih", "Transaksi lunas", "Rata-rata")
                        fun metricName(key: String) =
                            when (key) {
                                "Rata-rata" -> "Rata-rata bruto"
                                "Transaksi lunas" -> "Lunas termasuk refund"
                                else -> key
                            }
                        if (compact) {
                            Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = gap,
                            ) {
                                Text(metrics.first(), color = forest)
                                Title(valueText(summary.getValue(metrics.first())), 26)
                                metrics.drop(1).forEach {
                                    PairRow(metricName(it), valueText(summary.getValue(it)))
                                }
                            }
                        } else {
                            Row(
                                Modifier.fillMaxWidth().padding(20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                metrics.forEachIndexed { index, label ->
                                    Column(Modifier.weight(if (index == 1) 1f else 1.7f)) {
                                        Text(metricName(label), color = forest, fontSize = 15.sp)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            valueText(summary.getValue(label)),
                                            fontSize = if (index == 0) 28.sp else 24.sp,
                                            lineHeight = 34.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (index == 0) green else ink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    val breakdown: @Composable () -> Unit = {
                        ReportGroup(
                            "Rincian penjualan",
                            listOf("Penjualan kotor", "Refund", "Penjualan bersih").map {
                                listOf(it, summary.getValue(it))
                            },
                        )
                    }
                    val payment: @Composable () -> Unit = {
                        ReportGroup("Penerimaan bersih (termasuk titipan)", payments)
                    }
                    if (compact)
                        Column(verticalArrangement = gap) {
                            payment()
                            breakdown()
                        }
                    else
                        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            Box(Modifier.weight(1f)) { payment() }
                            Box(Modifier.weight(1f)) { breakdown() }
                        }
                }
                item {
                    val indicators = reportBook.getValue("Indikator")
                    if (compact) Column(verticalArrangement = gap) {
                        ReportGroup("Kinerja usaha", indicators.take(5))
                        ReportGroup("Kewajiban dan aktivitas", indicators.drop(5))
                    } else Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        Box(Modifier.weight(1.2f)) { ReportGroup("Kinerja usaha", indicators.take(5)) }
                        Box(Modifier.weight(1f)) { ReportGroup("Kewajiban dan aktivitas", indicators.drop(5)) }
                    }
                }
                if (s.open.isNotEmpty())
                    item {
                        Row(
                            Modifier.fillMaxWidth()
                                .background(Color(0xfffff5de), round)
                                .clickable(onClick = showBills)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${s.open.size} Open Bill saat ini", Modifier.weight(1f))
                            Text(
                                valueText(summary.getValue("Open Bill saat ini")) +
                                    " belum dibayar",
                                Modifier.weight(1.3f),
                                textAlign = TextAlign.End,
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Lihat Open Bill")
                        }
                    }
                item { Title("Transaksi terbaru", 18) }
                records(transactions, compact, limit = 5)
                if (transactions.size > 6)
                    item { TextButton({ tab = 1 }) { Text("Lihat semua transaksi") } }
            }
            1 -> records(transactions, compact)
            2 -> {
                item {
                    Options(listOf("Detail Produk", "Terlaris", "Kurang laku"), productView) { productView = it }
                    Text("Bruto neto produk sebelum diskon, pajak dan layanan; unit neto sudah mengurangi refund.", color = muted)
                }
                records(reportBook.getValue(productView), compact)
            }
            3 -> {
                val costs = reportBook.getValue("Pengeluaran")
                item { ReportGroup("Pengeluaran", listOf(costs.last())) }
                records(costs.dropLast(1), compact)
            }
            5 -> {
                item {
                    ReportGroup("Perbandingan periode", reportBook.getValue("Perbandingan"))
                    val busiest = reportBook.getValue("Jam ramai").drop(1).firstOrNull()
                    if (busiest != null) PairRow("Jam tersibuk", "${busiest[0]} · ${busiest[1]} transaksi")
                    Options(listOf("Harian", "Bulanan", "Jam"), trend) { trend = it }
                }
                val rows = reportBook.getValue(trend).drop(1)
                val peak =
                    rows.maxOfOrNull { kotlin.math.abs(it.last() as Long) }?.coerceAtLeast(1L) ?: 1
                if (rows.isEmpty()) item { Text("Belum ada penjualan") }
                items(rows.size) { i ->
                    val row = rows[i]
                    val amount = row.last() as Long
                    PairRow(row.first().toString(), valueText(amount))
                    Box(Modifier.fillMaxWidth().height(8.dp).background(mint, round)) {
                        Box(
                            Modifier.fillMaxWidth(kotlin.math.abs(amount.toFloat() / peak))
                                .height(8.dp)
                                .background(
                                    if (amount < 0) MaterialTheme.colorScheme.error else green,
                                    round,
                                )
                        )
                    }
                }
            }
            6 -> records(reportBook.getValue(group), compact)
            7 -> records(reportBook.getValue("Semua Outlet"), compact)
            4 ->
                item {
                    ReportGroup(
                        "Perhitungan laba",
                        listOf(listOf("Penjualan bersih", summary.getValue("Penjualan bersih"))) +
                            income,
                    )
                }
        }
    }
}

private fun valueText(value: Any) =
    when {
        value !is Long -> value.toString().ifBlank { "—" }
        value < 0 -> "−" + money(-value)
        else -> money(value)
    }

@Composable
private fun ReportGroup(title: String, rows: Rows) {
    Column(Modifier.fillMaxWidth()) {
        Title(title, 17)
        Spacer(Modifier.height(6.dp))
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.first().toString(), Modifier.weight(1f), color = muted, fontSize = 15.sp)
                Text(
                    valueText(row.last()),
                    Modifier.weight(1f),
                    textAlign = TextAlign.End,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private fun LazyListScope.records(rows: Rows, compact: Boolean, limit: Int = Int.MAX_VALUE) {
    val titles = rows.first()
    if (rows.size == 1) {
        item { Text("Belum ada data. Pilih periode lain untuk melihat riwayat.", color = muted) }
        return
    }
    if (!compact) item { ReportLine(titles, true) }
    items(minOf(limit, rows.size - 1)) { i ->
        val row = rows[i + 1]
        if (compact) {
            PairRow(valueText(row.first()), valueText(row.last()))
            for (j in 1 until row.lastIndex) Text(
                "${titles[j]}  ${valueText(row[j])}",
                color = muted,
                fontSize = 14.sp,
            )
        } else ReportLine(row, false)
        HorizontalDivider()
    }
}

@Composable
private fun ReportLine(row: List<Any>, header: Boolean) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (header) Color(0xfff1f5f3) else Color.Transparent)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        row.forEachIndexed { i, value ->
            val last = i == row.lastIndex
            val weight =
                when {
                    last -> 1.3f
                    i == 0 -> 1.5f
                    else -> 1f
                }
            Text(
                valueText(value),
                Modifier.weight(weight).padding(end = 4.dp),
                color = if (header) muted else ink,
                fontSize = if (header) 13.sp else 15.sp,
                textAlign = if (last) TextAlign.End else TextAlign.Start,
                fontWeight = if (last || header) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
