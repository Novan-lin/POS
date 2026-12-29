package id.ombra.pos

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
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
    val costs = expenses.filterNot { it.purchase }.sumOf { it.amount }
    val missing = mutableSetOf<String>()
    fun cost(b: Bill, returned: Boolean) =
        b.lines.sumOf { line ->
            line.parts
                .filter { !returned || it.id in b.returned }
                .sumOf {
                    if (it.cost == null) missing.add(it.name)
                    (it.cost ?: 0L) * it.qty * line.qty
                }
        }
    val hpp = sales.sumOf { cost(it, false) } - refunds.sumOf { cost(it, true) }
    val summary: Rows =
        listOf(
            listOf("Periode", "$start hingga $end"),
            listOf("Transaksi lunas", sales.size),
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
            b.customer,
            b.method,
            if (reverse) -b.total else b.total,
        )
    val products =
        sales
            .flatMap { it.lines }
            .groupBy { it.id }
            .values
            .sortedByDescending { group -> group.sumOf { it.qty } }
    return linkedMapOf(
        "Ringkasan" to summary,
        "Transaksi" to
            listOf(listOf("Waktu", "Nomor", "Pelanggan", "Metode", "Nilai")) +
                (sales.map { transaction(it, false) } + refunds.map { transaction(it, true) })
                    .sortedByDescending { it.first().toString() },
        "Detail Produk" to
            listOf(listOf("Produk", "Unit terjual", "Bruto")) +
                products.map { group ->
                    listOf(group.first().name, group.sumOf { it.qty }, group.sumOf { it.amount })
                },
        "Pembayaran" to
            listOf("Cash", "QRIS").map { method ->
                listOf(
                    method,
                    sales.filter { it.method == method }.sumOf { it.total } -
                        refunds.filter { it.method == method }.sumOf { it.total },
                )
            },
        "Pengeluaran" to
            listOf(listOf("Tanggal", "Nama", "Kategori", "Sumber", "Nominal")) +
                expenses.map { listOf(it.date, it.name, it.category, it.source, it.amount) } +
                listOf(listOf("Total pengeluaran", expenses.sumOf { it.amount })),
        "Laba Rugi" to
            listOf(
                listOf("Biaya operasional", costs),
                listOf("HPP tercatat", hpp),
                listOf(
                    "Estimasi laba",
                    if (missing.isEmpty()) net - costs - hpp else "Belum lengkap",
                ),
            ) + missing.map { listOf("Modal belum diisi", it) },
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

fun pdf(book: Map<String, Rows>, name: String, output: OutputStream) {
    val document = PdfDocument()
    try {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNo = 0
        fun newPage(): PdfDocument.Page {
            val p = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNo).create())
            paint.textSize = 15f
            paint.color = 0xff103e32.toInt()
            p.canvas.drawText(name.take(44), 30f, 36f, paint)
            paint.textSize = 10f
            p.canvas.drawText("Dicetak ${now()}     •     Hal. $pageNo", 390f, 36f, paint)
            return p
        }
        var page = newPage()
        var y = 62f
        fun line(text: String, heading: Boolean = false) {
            if (y > if (heading) 775 else 804) {
                document.finishPage(page)
                page = newPage()
                y = 62f
            }
            paint.isFakeBoldText = heading
            paint.textSize = if (heading) 13f else 10f
            page.canvas.drawText(text, 30f, y, paint)
            y += if (heading) 22 else 16
        }
        book.forEach { (section, rows) ->
            y += 8
            line(section, true)
            rows.forEach { row ->
                var text =
                    row.joinToString("    •    ") { if (it is Long) money(it) else it.toString() }
                paint.textSize = 10f
                while (text.isNotEmpty()) {
                    val n = paint.breakText(text, true, 530f, null).coerceAtLeast(1)
                    line(text.take(n))
                    text = text.drop(n)
                }
            }
        }
        document.finishPage(page)
        document.writeTo(output)
    } finally {
        document.close()
    }
}
