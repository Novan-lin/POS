package id.ombra.pos

import kotlinx.serialization.Serializable
import java.math.BigInteger

// A split is allocation of an existing order, not re-pricing separate orders.
// Preserve exact rupiah through proportion + remainder and lock item/price changes.
@Serializable
data class SplitPricing(
    val subtotal: Long,
    val discount: Long,
    val tax: Long,
    val serviceFee: Long,
    val manualApproval: Boolean = false,
)

private fun share(total: Long, part: BigInteger, whole: BigInteger): Long =
    if (whole.signum() == 0) 0L else (total.toBigInteger() * part / whole).toLong()

fun Bill.splitParts(counts: Map<Int, Int>): Pair<Bill, Bill> {
    require(lines.isNotEmpty() && counts.keys.all { it in lines.indices }) { "Pilih item untuk tagihan pertama" }
    fun frozen(line: Line, quantity: Int): Line = line.copy(
        qty = quantity, price = line.unitPrice - line.modifiers.sumOf { it.price },
        bulkQty = 0, bulkPrice = 0L, bulkAcrossOptions = false,
    )
    val left = mutableListOf<Line>()
    val right = mutableListOf<Line>()
    lines.forEachIndexed { index, line ->
        val qty = counts[index] ?: 0
        require(qty in 0..line.qty) { "Jumlah split tidak valid" }
        if (qty > 0) left += frozen(line, qty)
        if (qty < line.qty) right += frozen(line, line.qty - qty)
    }
    require(left.isNotEmpty() && right.isNotEmpty()) { "Kedua tagihan harus memiliki item" }
    val firstSubtotal = left.sumOf { it.amount }
    val secondSubtotal = right.sumOf { it.amount }
    require(firstSubtotal + secondSubtotal == subtotal)
    val firstDiscount = share(discount, firstSubtotal.toBigInteger(), subtotal.toBigInteger())
    val secondDiscount = discount - firstDiscount
    val firstBeforePoints = firstSubtotal - firstDiscount
    val secondBeforePoints = secondSubtotal - secondDiscount
    val firstPoints = minOf(used, firstBeforePoints / pointValue)
    val secondPoints = used - firstPoints
    require(secondPoints <= secondBeforePoints / pointValue) { "Poin tidak dapat dibagi utuh. Lepas poin atau ubah pilihan item." }
    val firstBase = firstBeforePoints - firstPoints * pointValue
    fun weighted(group: List<Line>) = group.fold(BigInteger.ZERO) { sum, line ->
        sum + line.amount.toBigInteger() * line.taxRate.toBigInteger()
    }
    val leftWeight = weighted(left)
    val firstTax = share(tax, leftWeight, leftWeight + weighted(right))
    val firstService = share(serviceFee, firstBase.toBigInteger(), base.toBigInteger())
    fun part(rows: List<Line>, sub: Long, disc: Long, points: Long, taxPart: Long, servicePart: Long) =
        copy(lines = rows, fixed = 0L, used = points,
            splitPricing = SplitPricing(sub, disc, taxPart, servicePart, manualFreeSale))
    val first = part(left, firstSubtotal, firstDiscount, firstPoints, firstTax, firstService)
    val second = part(right, secondSubtotal, secondDiscount, secondPoints, tax - firstTax, serviceFee - firstService)
    require(first.total + second.total == total) { "Jumlah tagihan split berubah" }
    require(first.base >= 0L && second.base >= 0L)
    return first to second
}

fun Store.splitDraft(expected: Bill, counts: Map<Int, Int>, actor: String): Store {
    require(has("Open Bill") && draft == expected && draft.paid.isBlank()) { "Aktifkan Open Bill dan pilih ulang pesanan" }
    checkOrder()
    val original = numbered(draft)
    val (firstPart, secondPart) = original.splitParts(counts)
    val label = original.customer.ifBlank { if (original.table.isBlank()) "Split #${original.number}" else "" }
    val first = firstPart.copy(customer = label)
    val remaining = open.filterNot { it.id == original.id }
    val interim = copy(open = listOf(first) + remaining, seated = seat(original))
    val second = interim.numbered(secondPart.copy(id = uid(), queue = 0, queueDate = "", customer = label))
    val next = interim.copy(open = listOf(first, second) + remaining, draft = first)
    next.checkOrder()
    require(combinedNeeds(first, second) == original.needs)
    return next.log(actor, "Split #${original.number} → #${first.number} dan #${second.number}")
}

private fun combinedNeeds(first: Bill, second: Bill): Map<String, Int> =
    (first.needs.keys + second.needs.keys).associateWith { (first.needs[it] ?: 0) + (second.needs[it] ?: 0) }
