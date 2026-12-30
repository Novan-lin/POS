package id.ombra.pos

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.math.BigInteger
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

typealias Rows = List<List<Any>>

fun report(s: Store, start: String, end: String): Map<String, Rows> {
    fun within(time: String) = time.take(10) in start..end
    val sales = s.history.filter { within(it.paid) }
    val refunds = s.history.filter { it.paid.isNotEmpty() && within(it.reversed) }
    val expenses = s.expenses.filter { within(it.date) }
    val gross = sales.sumOf { it.total }
    val refund = refunds.sumOf { it.total }
    val net = gross - refund
    val taxes = sales.sumOf { it.tax } - refunds.sumOf { it.tax }
    val service = sales.sumOf { it.serviceFee } - refunds.sumOf { it.serviceFee }
    val discounts = sales.sumOf { it.subtotal - it.base } - refunds.sumOf { it.subtotal - it.base }
    val cashEvents =
        s.history
            .filter { it.paid.isNotBlank() }
            .flatMap { b ->
                val receipts =
                    b.collections.ifEmpty {
                        if (b.method == "Kasbon") emptyList()
                        else listOf(Settlement(b.total, b.method, b.paid, "", b.staff))
                    }
                receipts.map { b to it } +
                    if (b.reversed != "")
                        receipts.map { b to it.copy(time = b.reversed, amount = -it.amount) }
                    else emptyList()
            }
            .filter { within(it.second.time) }
            .sortedByDescending { it.second.time }
    val walletEvents = s.wallet.filter { within(it.time) }
    val trend = (sales.map { it.paid to it.total } + refunds.map { it.reversed to -it.total })
    fun totals(title: String, key: (String) -> String): Rows =
        listOf(listOf(title, "Penjualan bersih")) +
            trend
                .groupBy { key(it.first) }
                .toSortedMap()
                .map { (k, v) -> listOf(k, v.sumOf { it.second }) }
    val costs = expenses.filterNot { it.purchase }.sumOf { it.amount }
    val missing = mutableSetOf<String>()
    fun cost(b: Bill, returned: Boolean): BigInteger =
        b.lines.fold(BigInteger.ZERO) { total, line ->
            val ingredients = line.consumedParts
                .filter { !returned || it.id in b.returned }
                .fold(BigInteger.ZERO) { sum, part ->
                    if (part.cost == null) missing.add(part.name)
                    sum + (part.cost ?: 0L).toBigInteger() * part.qty.toBigInteger() * line.qty.toBigInteger()
                }
            val extras = line.modifiers.filter { it.part == null && (!returned || line.id in b.returned) }
                .fold(BigInteger.ZERO) { sum, option ->
                    if (option.cost == null) missing.add("${line.name}: ${option.name}")
                    sum + (option.cost ?: 0L).toBigInteger() * line.qty.toBigInteger()
                }
            total + ingredients + extras
        }
    val hpp = sales.fold(BigInteger.ZERO) { sum, b -> sum + cost(b, false) } -
        refunds.fold(BigInteger.ZERO) { sum, b -> sum + cost(b, true) }
    fun exactMoney(value: BigInteger): Any =
        if (value.bitLength() <= 63) value.toLong() else "Nominal melebihi batas"
    val grossProfit = net.toBigInteger() - taxes.toBigInteger() - hpp
    val operatingProfit = grossProfit - costs.toBigInteger()
    // Aggregate consumption once, not once per ingredient. Int quantities are per bill;
    // across a long reporting period they can exceed Int.MAX_VALUE.
    val usedIngredients = mutableMapOf<String, Long>()
    fun recordUsage(bill: Bill, reversed: Boolean) {
        bill.needs.forEach { (id, quantity) ->
            if (!reversed || id in bill.returned) {
                val delta = if (reversed) -quantity.toLong() else quantity.toLong()
                usedIngredients[id] = Math.addExact(usedIngredients[id] ?: 0L, delta)
            }
        }
    }
    sales.forEach { recordUsage(it, false) }
    refunds.forEach { recordUsage(it, true) }
    val summary: Rows =
        listOf(
            listOf("Periode", "$start hingga $end"),
            listOf(
                "Transaksi lunas",
                sales.count { b ->
                    b.method != "Kasbon" ||
                        b.collections.filter { it.time.take(10) <= end }.sumOf { it.amount } ==
                            b.total
                },
            ),
            listOf("Penjualan kotor", gross),
            listOf("Refund", refund),
            listOf("Penjualan bersih", net),
            listOf("Rata-rata", gross / sales.size.coerceAtLeast(1)),
            listOf("Open Bill saat ini", s.open.sumOf { it.total }),
        )
    fun transaction(b: Bill, reverse: Boolean) =
        listOf(
            if (reverse) b.reversed else b.paid,
            "#" + b.number,
            b.atTable(),
            b.method,
            if (reverse) -b.total else b.total,
        )
    data class ProductMetric(
        val name: String,
        var sold: Long = 0L,
        var reversed: Long = 0L,
        var value: Long = 0L,
    ) {
        val units get() = sold - reversed
        fun row(): List<Any> = listOf(name, sold.toBigInteger(), reversed.toBigInteger(), units.toBigInteger(), value)
    }
    val productMetrics = linkedMapOf<String, ProductMetric>()
    sales.forEach { bill -> bill.lines.forEach { line ->
        productMetrics.getOrPut(line.id) { ProductMetric(line.name) }.apply {
            sold += line.qty; value += line.amount
        }
    } }
    refunds.forEach { bill -> bill.lines.forEach { line ->
        productMetrics.getOrPut(line.id) { ProductMetric(line.name) }.apply {
            reversed += line.qty; value -= line.amount
        }
    } }
    s.items.filter(s::inCatalog).forEach { productMetrics.putIfAbsent(it.id, ProductMetric(it.name)) }
    val productHeader = listOf("Produk", "Terjual", "Refund unit", "Unit neto", "Bruto neto")
    val products = productMetrics.values.sortedWith(compareByDescending<ProductMetric> { it.units }.thenBy { it.name })
    val activeIds = s.items.filter(s::inCatalog).mapTo(hashSetOf()) { it.id }
    val low = productMetrics.filterKeys { it in activeIds }.values.sortedWith(compareBy<ProductMetric> { it.units }.thenBy { it.name })
    val peakHours = sales.groupBy { it.paid.drop(11).take(2) + ":00" }.entries
        .sortedWith(compareByDescending<Map.Entry<String, List<Bill>>> { it.value.size }.thenBy { it.key })
    val prior = runCatching {
        val from = LocalDate.parse(start)
        val to = LocalDate.parse(end)
        require(!from.isAfter(to))
        val previousStart = from.minusDays(java.time.temporal.ChronoUnit.DAYS.between(from, to) + 1).toString()
        val previousEnd = from.minusDays(1).toString()
        val previousNet = s.history.filter { it.paid.take(10) in previousStart..previousEnd }.sumOf { it.total } -
            s.history.filter { it.paid.isNotBlank() && it.reversed.take(10) in previousStart..previousEnd }.sumOf { it.total }
        listOf(listOf("Periode sebelumnya", "$previousStart hingga $previousEnd"),
            listOf("Penjualan bersih sebelumnya", previousNet), listOf("Penjualan bersih kini", net),
            listOf("Selisih", net - previousNet))
    }.getOrElse { emptyList() }
    val debtRows = s.history.filter {
        it.method == "Kasbon" && it.paid.take(10) <= end &&
            (it.reversed.isEmpty() || it.reversed.take(10) > end)
    }.map { b ->
        listOf(b.number, b.customer, b.total - b.collections.filter { it.time.take(10) <= end }.sumOf { it.amount })
    }.filter { it.last() != 0L }
    val walletBefore = s.wallet.filter { it.time.take(10) < start }.groupBy { it.client }.mapValues { (_, entries) -> entries.sumOf { it.amount } }
    val walletDelta = walletEvents.groupBy { it.client }.mapValues { (_, entries) -> entries.sumOf { it.amount } }
    val walletRows = s.customers.map { c ->
        val before = walletBefore[c.id] ?: 0L
        val delta = walletDelta[c.id] ?: 0L
        listOf(c.name, before, delta, before + delta)
    }.filter { it[1] != 0L || it[2] != 0L }
    val walletEnd = walletBefore.values.sum() + walletDelta.values.sum()
    val shiftExpected = s.expectedAllShifts()
    return linkedMapOf(
        "Ringkasan" to summary,
        "Identitas outlet" to listOf(listOf("Outlet", s.outletLabel), listOf("Nama usaha", s.shop.name), listOf("Periode", "$start hingga $end")),
        "Transaksi" to
            listOf(listOf("Waktu", "Nomor", "Pelanggan", "Metode", "Nilai")) +
                (sales.map { transaction(it, false) } + refunds.map { transaction(it, true) })
                    .sortedByDescending { it.first().toString() },
        "Detail Produk" to listOf(productHeader) + products.map { it.row() },
        "Terlaris" to listOf(productHeader) + products.filter { it.units > 0L }.take(10).map { it.row() },
        "Kurang laku" to listOf(productHeader) + low.take(10).map { it.row() },
        "Jam ramai" to listOf(listOf("Jam", "Transaksi", "Bruto")) +
            peakHours.map { listOf(it.key, it.value.size, it.value.sumOf { bill -> bill.total }) },
        "Perbandingan" to prior,
        "Indikator" to listOf(
            listOf("Pendapatan tanpa pajak", net - taxes),
            listOf("HPP tercatat", exactMoney(hpp)),
            listOf("Estimasi laba kotor", if (missing.isEmpty()) exactMoney(grossProfit) else "Belum lengkap"),
            listOf("Biaya operasional", costs),
            listOf("Estimasi hasil operasional", if (missing.isEmpty()) exactMoney(operatingProfit) else "Belum lengkap"),
            listOf("Piutang akhir periode", debtRows.sumOf { it.last() as Long }),
            listOf("Saldo titipan akhir periode", walletEnd),
            listOf("Jam tersibuk", peakHours.firstOrNull()?.let { "${it.key} · ${it.value.size} transaksi" } ?: "Belum ada"),
        ),
        "Pembayaran" to
            listOf("Cash", "QRIS").map { method ->
                listOf(
                    method,
                    cashEvents.filter { it.second.method == method }.sumOf { it.second.amount } +
                        if (method == "Cash") walletEvents.sumOf { it.cashDelta } else 0L,
                )
            },
        "Pengeluaran" to
            listOf(listOf("Tanggal", "Nama", "Kategori", "Sumber", "Nominal")) +
                expenses.map { listOf(it.date, it.name, it.category, it.source, it.amount) } +
                listOf(listOf("Total pengeluaran", expenses.sumOf { it.amount })),
        "Laba Rugi" to
            listOf(
                listOf("Biaya operasional", costs),
                listOf("HPP tercatat", exactMoney(hpp)),
                listOf(
                    "Estimasi laba",
                    if (missing.isEmpty()) exactMoney(operatingProfit) else "Belum lengkap",
                ),
                listOf("Pajak terutang neto", taxes),
                listOf("Layanan neto (termasuk)", service),
                listOf("Diskon dan poin neto", discounts),
                listOf("Estimasi laba kotor", if (missing.isEmpty()) exactMoney(grossProfit) else "Belum lengkap"),
            ) + missing.map { listOf("Modal belum diisi", it) },
        "Harian" to totals("Tanggal") { it.take(10) },
        "Bulanan" to totals("Bulan") { it.take(7) },
        "Jam" to totals("Jam") { it.drop(11).take(2) + ":00" },
        "Kasir" to
            (listOf(listOf("Kasir", "Transaksi", "Nilai penjualan")) +
                sales
                    .groupBy { it.staff.ifBlank { "Lama" } }
                    .map { (name, bills) -> listOf(name, bills.size, bills.sumOf { it.total }) }),
        "Piutang" to (listOf(listOf("Nomor", "Pelanggan", "Sisa akhir periode")) + debtRows),
        "Arus pembayaran" to
            (listOf(listOf("Waktu", "Nomor", "Metode", "Diterima")) +
                (cashEvents.filter { it.second.method != "Saldo" }.map { (b, c) -> listOf(c.time, b.number, c.method, c.amount) } +
                    walletEvents.filter { it.cashDelta != 0L }.map { listOf(it.time, it.bill.take(8), it.reason, it.cashDelta) })
                    .sortedByDescending { it.first().toString() }),
        "Saldo titipan" to (listOf(listOf("Pelanggan", "Saldo awal", "Mutasi periode", "Saldo akhir")) +
            walletRows + listOf(listOf("Total kewajiban", walletBefore.values.sum(), walletDelta.values.sum(), walletEnd))),
        "Survei" to
            (listOf(listOf("Waktu", "Nomor", "Nilai dari 5")) +
                sales.filter { it.rating > 0 }.map { listOf(it.paid, it.number, it.rating) }),
        "Bahan" to
            (listOf(listOf("Bahan", "Satuan", "Terpakai")) +
                s.items
                    .filter { it.unit != "" }
                    .map { p ->
                        listOf(
                            p.name,
                            p.unit,
                            // A non-currency integer Number remains numeric in XLSX and has no Rp prefix in UI/PDF.
                            (usedIngredients[p.id] ?: 0L).toBigInteger(),
                        )
                    }),
        "Shift" to
            (listOf(listOf("Mulai", "Pegawai", "Seharusnya", "Aktual", "Selisih")) +
                s.shifts
                    .filter { within(it.start) }
                    .map {
                        listOf(
                            it.start,
                            it.who,
                            shiftExpected.getValue(it.id),
                            it.actual ?: "Aktif",
                            it.actual?.minus(shiftExpected.getValue(it.id)) ?: "—",
                        )
                    }),
    )
}

private fun escapeXml(value: Any) =
    value
        .toString()
        .filter { it >= ' ' }
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

fun excel(book: Map<String, Rows>, output: OutputStream) {
    val ns = "http://schemas.openxmlformats.org"
    val sheet = "$ns/spreadsheetml/2006/main"
    val doc = "$ns/officeDocument/2006/relationships"
    val pkg = "$ns/package/2006"
    val mime = "application/vnd.openxmlformats-officedocument.spreadsheetml"
    val ids = 1..book.size
    ZipOutputStream(output).use { zip ->
        fun entry(name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray())
            zip.closeEntry()
        }
        entry(
            "[Content_Types].xml",
            """<Types xmlns="$pkg/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="$mime.sheet.main+xml"/>
            ${ids.joinToString("") { """<Override PartName="/xl/worksheets/s$it.xml" ContentType="$mime.worksheet+xml"/>""" }}
            </Types>""",
        )
        entry(
            "_rels/.rels",
            """<Relationships xmlns="$pkg/relationships"><Relationship Id="r1" Type="$doc/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
        )
        entry(
            "xl/workbook.xml",
            """<workbook xmlns="$sheet" xmlns:r="$doc"><sheets>${book.keys.mapIndexed { i, name ->
            """<sheet name="${escapeXml(name)}" sheetId="${i+1}" r:id="r${i+1}"/>"""
        }.joinToString("")}</sheets></workbook>""",
        )
        entry(
            "xl/_rels/workbook.xml.rels",
            """<Relationships xmlns="$pkg/relationships">${ids.joinToString("") {
            """<Relationship Id="r$it" Type="$doc/worksheet" Target="worksheets/s$it.xml"/>"""
        }}</Relationships>""",
        )
        book.values.forEachIndexed { i, rows ->
            entry(
                "xl/worksheets/s${i+1}.xml",
                buildString {
                    append(
                        """<worksheet xmlns="$sheet"><cols><col min="1" max="5" width="28" customWidth="1"/></cols><sheetData>"""
                    )
                    rows.forEach { row ->
                        append("<row>")
                        row.forEach { value ->
                            if (value is Number) append("<c><v>$value</v></c>")
                            else
                                append(
                                    """<c t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>"""
                                )
                        }
                        append("</row>")
                    }
                    append("</sheetData></worksheet>")
                },
            )
        }
    }
}

data class PdfLine(val text: String, val y: Int, val heading: Boolean = false)

// Testable layout and pagination, independent of the Android native PDF canvas.
// Stream a page at a time rather than retaining the full laid-out report.
fun layoutPdf(book: Map<String, Rows>, wrap: (String) -> List<String>, page: (List<PdfLine>) -> Unit) {
    val lines = mutableListOf<PdfLine>()
    var y = 62
    fun flush() {
        if (lines.isNotEmpty()) page(lines.toList())
        lines.clear()
        y = 62
    }
    fun add(text: String, heading: Boolean = false) {
        if (y > if (heading) 770 else 804) flush()
        lines += PdfLine(text, y, heading)
        y += if (heading) 22 else 16
    }
    book.forEach { (section, rows) ->
        y += 8
        add(section, true)
        rows.forEach { row ->
            val text = row.joinToString("    •    ") { if (it is Long) money(it) else it.toString() }
            wrap(text).forEach { add(it) }
        }
    }
    if (lines.isEmpty() && book.isEmpty()) add("Belum ada data")
    flush()
}

fun pdf(book: Map<String, Rows>, name: String, output: OutputStream) {
    val document = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNo = 0
        fun wrap(text: String): List<String> {
            paint.isFakeBoldText = false
            paint.textSize = 10f
            var rest = text
            val lines = mutableListOf<String>()
            while (rest.isNotEmpty()) {
                val n = paint.breakText(rest, true, 530f, null).coerceAtLeast(1)
                lines += rest.take(n)
                rest = rest.drop(n)
            }
            return lines.ifEmpty { listOf("") }
        }
        layoutPdf(book, ::wrap) { lines ->
            val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNo).create())
            try {
                paint.textSize = 15f
                paint.isFakeBoldText = true
                paint.color = 0xff103e32.toInt()
                page.canvas.drawText(name.take(44), 30f, 36f, paint)
                paint.textSize = 10f
                paint.isFakeBoldText = false
                page.canvas.drawText("Dicetak ${now()}     •     Hal. $pageNo", 390f, 36f, paint)
                lines.forEach { line ->
                    paint.isFakeBoldText = line.heading
                    paint.textSize = if (line.heading) 13f else 10f
                    page.canvas.drawText(line.text, 30f, line.y.toFloat(), paint)
                }
            } finally { document.finishPage(page) }
        }
        document.writeTo(output)
    } finally {
        document.close()
    }
}
