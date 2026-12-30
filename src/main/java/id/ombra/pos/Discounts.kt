package id.ombra.pos

import kotlinx.serialization.Serializable

@Serializable
data class DiscountPreset(val name: String, val rate: Int = 0, val fixed: Long = 0, val id: String = uid()) {
    fun display() = if (rate > 0) "$rate%" else money(fixed)
    fun validate() {
        require(name.isNotBlank() && name.length <= 120) { "Isi nama diskon" }
        require((rate in 1..100 && fixed == 0L) || (rate == 0 && fixed in 1..999999999L)) { "Periksa nilai diskon" }
    }
}

fun Rules.validateDiscounts() {
    require(discounts.size <= 50)
    require(discounts.map { it.id }.distinct().size == discounts.size)
    require(discounts.map { it.name.trim().lowercase() }.distinct().size == discounts.size)
    discounts.forEach { it.validate() }
}

fun Store.saveDiscount(preset: DiscountPreset, owner: Boolean): Store {
    require(owner && has("Diskon")) { "Hanya Owner dapat mengelola diskon" }
    val value = preset.copy(name = preset.name.trim())
    value.validate()
    val list = if (rules.discounts.any { it.id == value.id }) rules.discounts.map { if (it.id == value.id) value else it }
        else rules.discounts + value
    val next = rules.copy(discounts=list)
    next.validateDiscounts()
    return copy(rules=next)
}

fun Store.deleteDiscount(id: String, owner: Boolean): Store {
    require(owner && has("Diskon")) { "Hanya Owner dapat mengelola diskon" }
    return copy(rules=rules.copy(discounts=rules.discounts.filterNot { it.id == id }))
}

fun Store.applyDiscount(rate: Int, fixed: Long): Store {
    require(draft.splitPricing == null) { "Diskon tagihan split terkunci" }
    require(has("Diskon") && draft.lines.isNotEmpty()) { "Diskon nonaktif atau keranjang kosong" }
    require(rate in 0..100 && fixed in 0..draft.fixedLimit && (rate == 0 || fixed == 0L)) { "Periksa nilai diskon" }
    return copy(draft=draft.copy(rate=rate, fixed=fixed, used=0L))
}

fun Rules.withPercentages(dineText:String,takeText:String,memberText:String):Rules? {
 fun rate(text:String)=text.toIntOrNull()?.takeIf{it in 0..100}
 return copy(
 dine=if("Layanan" in features)rate(dineText)?:return null else dine,
 take=if("Layanan" in features)rate(takeText)?:return null else take,
 member=if("Membership" in features)rate(memberText)?:return null else member)
}

val Bill.fixedLimit: Long
    get() = subtotal - subtotal * loyalty / 100

val Bill.manualFreeSale: Boolean
    get() = splitPricing?.manualApproval == true || (subtotal > 0 && discount == subtotal && (fixed > 0 || rate == 100))

// Recalculate after quantity, bulk price or membership changes.
fun Bill.reprice(): Bill {
    val next = if (fixed > fixedLimit) copy(fixed = 0) else this
    return if (next.base < 0) next.copy(used = 0) else next
}
