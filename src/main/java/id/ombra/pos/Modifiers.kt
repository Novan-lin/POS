package id.ombra.pos

import kotlinx.serialization.Serializable

@Serializable
data class ModifierChoice(
    val name: String,
    val price: Long = 0L,
    val cost: Long? = null,
    val ingredient: String = "",
    val quantity: Int = 0,
    val id: String = uid(),
)

@Serializable
data class ModifierGroup(
    val name: String,
    val choices: List<ModifierChoice>,
    val required: Boolean = false,
    val multiple: Boolean = false,
    val id: String = uid(),
)

// Store the selected name, additional selling price and cost/ingredient at order time.
@Serializable
data class ModifierSelection(
    val group: String,
    val name: String,
    val price: Long,
    val cost: Long?,
    val part: Part? = null,
    val id: String,
)

fun Store.validateModifiers(p: Item) {
    val groups = p.modifierGroups
    require(groups.size <= 8 && (groups.isEmpty() || p.unit.isBlank())) { "Pilihan hanya untuk produk jual (maks. 8 kelompok)" }
    require(groups.map { it.name.trim().lowercase() }.distinct().size == groups.size &&
        groups.map { it.id }.distinct().size == groups.size) { "Kelompok pilihan ganda" }
    val choices = groups.flatMap { it.choices }
    require(choices.map { it.id }.distinct().size == choices.size) { "ID pilihan ganda" }
    groups.forEach { g ->
        require(g.name.isNotBlank() && g.name.length <= 60 && g.choices.size in 1..20) { "Isi kelompok dan 1–20 pilihan" }
        require(g.choices.map { it.name.trim().lowercase() }.distinct().size == g.choices.size) { "Nama pilihan ganda" }
        g.choices.forEach { c ->
            require(c.id.isNotBlank() && c.name.isNotBlank() && c.name.length <= 80 &&
                c.price in 0..999999999L && (c.cost == null || c.cost in 0..999999999L)) { "Periksa pilihan, harga dan modal" }
            if (c.ingredient.isBlank()) require(c.quantity == 0) { "Pilih bahan tambahan" }
            else require(c.ingredient != p.id && item(c.ingredient).unit.isNotBlank() &&
                c.quantity in 1..999999 && c.cost == null) { "Periksa bahan dan jumlah tambahan" }
        }
    }
}

fun Store.selectModifiers(p: Item, selected: Set<String>): List<ModifierSelection> {
    validateModifiers(p)
    require(selected.all { id -> p.modifierGroups.any { g -> g.choices.any { it.id == id } } }) { "Pilihan berubah. Pilih ulang." }
    return p.modifierGroups.flatMap { g ->
        val choices = g.choices.filter { it.id in selected }
        require(!g.required || choices.isNotEmpty()) { "Pilih ${g.name}" }
        require(g.multiple || choices.size <= 1) { "Pilih satu ${g.name}" }
        choices.map { c ->
            val part = if (c.ingredient.isBlank()) null else item(c.ingredient).let {
                Part(it.id, it.name, c.quantity, it.cost)
            }
            val cost = if (part != null) null else c.cost ?: if (c.price == 0L) 0L else null
            ModifierSelection(g.name, c.name, c.price, cost, part, c.id)
        }
    }
}
