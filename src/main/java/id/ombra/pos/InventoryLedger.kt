package id.ombra.pos

fun stockUnits(base: String): List<String> = when (base) {
    "g" -> listOf("g", "kg")
    "ml" -> listOf("ml", "L")
    "pcs" -> listOf("pcs")
    else -> listOf("unit")
}

// Stock and recipes use integral g/ml/pcs. Reject fractional base units, wrong
// dimension, and quantities that don't fit rather than silently rounding.
fun baseUnits(text: String, from: String, base: String): Int? {
    if (from !in stockUnits(base) || !text.matches(Regex("[0-9]+([.,][0-9]{1,3})?"))) return null
    if (from !in listOf("kg", "L") && text.any { it == '.' || it == ',' }) return null
    val multiplier = if (from in listOf("kg", "L")) 1000 else 1
    return runCatching { text.replace(',', '.').toBigDecimal().multiply(multiplier.toBigDecimal()).intValueExact() }
        .getOrNull()?.takeIf { it >= 0 }
}

fun Store.adjustStock(id: String, kind: String, amount: Int, reason: String, actor: String): Store {
    require(kind in listOf("Masuk", "Keluar", "Rusak", "Hitung fisik") && reason.isNotBlank()) { "Isi jenis dan alasan mutasi" }
    require(amount >= if (kind == "Hitung fisik") 0 else 1) { "Periksa jumlah stok" }
    val old = item(id)
    val stock = requireNotNull(old.stock) { "Stok tidak dilacak" }
    val next = try {
        when (kind) {
            "Masuk" -> Math.addExact(stock, amount)
            "Hitung fisik" -> amount
            else -> Math.subtractExact(stock, amount)
        }
    } catch (_: ArithmeticException) { throw IllegalArgumentException("Jumlah stok terlalu besar") }
    require(next >= reserved(id)) { "Stok di bawah jumlah yang dicadangkan" }
    val event = "$kind · ${reason.trim()} · $actor"
    val updated = put(old.copy(stock = next), event)
    val recorded = if (next == stock) updated.copy(changes = listOf(Change(old.name, stock, next, event)) + updated.changes) else updated
    return recorded.log(actor, "$kind · ${old.name} · $stock → $next")
}
