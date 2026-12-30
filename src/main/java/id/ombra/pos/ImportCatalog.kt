package id.ombra.pos

import kotlinx.serialization.encodeToString

fun header(client: Boolean) =
    if (client) "Nama;Telepon;Member" else "Nama;Kategori;Harga;Modal;Stok;Barcode"

private val catalogHeaderV1 = header(false) + ";Minimum;Aktif;Unit;Kedaluwarsa;Pajak;Qty Grosir;Harga Grosir;ID;Resep;Paket"
private val catalogHeaderV2 = catalogHeaderV1 + ";Favorit"
val catalogHeader = catalogHeaderV2 + ";Opsi JSON"

private val formulaChars = setOf('=', '+', '-', '@', '\'')

fun safeCsv(t: String): String {
    val clean = t.replace('\n', ' ').replace('\r', ' ')
    val escaped = if (clean.trimStart().firstOrNull() in formulaChars) "'$clean" else clean
    return if (escaped.any { it == ';' || it == '"' }) "\"${escaped.replace("\"", "\"\"")}\"" else escaped
}

private fun csvFields(row: String): List<String> {
    val result = mutableListOf<String>()
    val cell = StringBuilder()
    var quoted = false
    var closed = false
    var i = 0
    fun finish() {
        val raw = cell.toString().trim()
        result.add(if (raw.startsWith("'") && raw.drop(1).trimStart().firstOrNull() in formulaChars) raw.drop(1) else raw)
        cell.clear()
        closed = false
    }
    while (i < row.length) {
        val c = row[i++]
        when {
            quoted && c == '"' && i < row.length && row[i] == '"' -> { cell.append('"'); i++ }
            quoted && c == '"' -> { quoted = false; closed = true }
            quoted -> cell.append(c)
            c == ';' -> finish()
            closed && c.isWhitespace() -> Unit
            closed -> error("Karakter setelah tanda kutip")
            c == '"' && cell.isEmpty() -> quoted = true
            c == '"' -> error("Tanda kutip tidak valid")
            else -> cell.append(c)
        }
    }
    require(!quoted) { "Tanda kutip belum ditutup" }
    finish()
    return result
}

fun catalogRow(p: Item): String {
    fun refs(values: Map<String, Int>) = values.entries.joinToString(",") { "${it.key}=${it.value}" }
    return listOf(p.name, p.group, p.price, p.cost, p.stock, p.barcode, p.minimum,
        if (p.active) 1 else 0, p.unit, p.expiry, p.taxRate, p.bulkQty, p.bulkPrice,
        p.id, refs(p.recipe), refs(p.parts), if (p.favorite) 1 else 0, storeJson.encodeToString(p.modifierGroups)).joinToString(";") { safeCsv(it?.toString().orEmpty()) }
}

private fun catalogItem(f: List<String>, extended: Boolean): Item {
    fun n(index: Int) = f[index].takeIf(String::isNotEmpty)?.toInt() ?: 0
    fun long(index: Int) = f[index].takeIf(String::isNotEmpty)?.toLong() ?: 0L
    if (!extended) return Item(f[0], f[1], f[2].toLong(), f[3].takeIf(String::isNotEmpty)?.toLong(), f[4].takeIf(String::isNotEmpty)?.toInt(), barcode = f[5])
    fun key(value: String) = value.also { require(it.matches(Regex("[A-Za-z0-9_-]{1,80}"))) { "ID produk tidak valid" } }
    fun refs(value: String): Map<String, Int> {
        val result = linkedMapOf<String, Int>()
        if (value.isNotEmpty()) value.split(',').forEach { pair ->
            val bits = pair.split('=')
            require(bits.size == 2 && result.put(key(bits[0]), bits[1].toInt()) == null) { "Referensi produk tidak valid atau ganda" }
        }
        return result
    }
    require(f[7] in listOf("", "0", "1")) { "Aktif harus 1 atau 0" }
    require(f.getOrNull(16) in listOf(null, "", "0", "1")) { "Favorit harus 1 atau 0" }
    require(f[8] in listOf("", "g", "ml", "pcs")) { "Unit bahan harus g, ml, atau pcs" }
    return Item(f[0], f[1], f[2].toLong(), f[3].takeIf(String::isNotEmpty)?.toLong(), f[4].takeIf(String::isNotEmpty)?.toInt(),
        minimum = n(6), active = f[7] != "0", unit = f[8], expiry = f[9], taxRate = n(10), bulkQty = n(11), bulkPrice = long(12),
        barcode = f[5], id = if (f[13].isBlank()) uid() else key(f[13]), recipe = refs(f[14]), parts = refs(f[15]), favorite = f.getOrNull(16) == "1",
        modifierGroups = f.getOrNull(17)?.takeIf { it.isNotBlank() }?.let { storeJson.decodeFromString<List<ModifierGroup>>(it) }.orEmpty())
}

fun Store.importCsv(client: Boolean, lines: List<String>): Store {
    val h = lines.firstOrNull()?.removePrefix("\uFEFF")
    val extended = !client && h in listOf(catalogHeaderV1, catalogHeaderV2, catalogHeader)
    val columns = if (client) 3 else when (h) { catalogHeader -> 18; catalogHeaderV2 -> 17; catalogHeaderV1 -> 16; else -> 6 }
    require(lines.size in 2..2001 && (h == header(client) || extended)) { "Gunakan templat dengan 1–2000 baris data" }
    fun <T> checked(index: Int, load: () -> T): T {
        try { return load() } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Baris $index: ${e.message ?: "periksa data"}")
        } catch (e: IllegalStateException) {
            throw IllegalArgumentException("Baris $index: ${e.message ?: "periksa data"}")
        } catch (e: NoSuchElementException) {
            throw IllegalArgumentException("Baris $index: referensi produk tidak ditemukan")
        }
    }
    val rows = lines.drop(1).mapIndexed { index, row -> checked(index+2) {
        val f = csvFields(row)
        require(f.size == columns) { "Jumlah kolom tidak cocok" }
        require(f.withIndex().all { (i, v) -> v.length <= if (extended && i >= 14) 65536 else 120 }) { "Isi kolom terlalu panjang" }
        (index+2) to f
    } }
    if (client) return rows.fold(this) { store, (index, f) -> checked(index) {
        require(f[2] in listOf("0", "1")) { "Member harus 0 atau 1" }
        store.putClient(Customer(f[0], f[1], f[2] == "1"))
    } }
    val products = rows.map { (index, f) -> index to checked(index) { catalogItem(f, extended) } }
    return products.sortedBy { (_, p) -> if (p.unit.isNotBlank()) 0 else if (p.parts.isNotEmpty()) 2 else 1 }
        .fold(this) { store, (index, p) -> checked(index) {
            require(store.items.none { it.id == p.id || (it.name.equals(p.name,true) && it.group == p.group) }) { "Produk sudah terdaftar" }
            store.put(p, "Impor katalog")
        } }
}
