package id.ombra.pos

import kotlinx.serialization.Serializable

@Serializable
data class PointPolicy(
    val spend: Long = 10_000,
    val value: Long = 1_000,
    val minimum: Long = 1,
    val cap: Int = 100,
    val combine: Boolean = true,
) {
    fun valid() = spend in 1..999_999_999L && value in 1..999_999_999L &&
        minimum in 1..999_999_999L && cap in 0..100

    fun limit(b: Bill): Long {
        if (!combine && b.loyalty > 0) return 0
        val eligible = (b.subtotal - b.discount).coerceAtLeast(0L)
        val maximum = (eligible / 100 * cap + eligible % 100 * cap / 100) / value
        return if (maximum >= minimum) maximum else 0
    }

    fun blocked(b: Bill, available: Long): String? = when {
        cap == 0 -> "Penukaran poin dinonaktifkan oleh owner."
        !combine && b.loyalty > 0 -> "Poin tidak bisa digabung dengan diskon member."
        available < minimum -> "Minimal tukar $minimum poin. Tersedia $available poin."
        limit(b) == 0L -> "Batas $cap% dari sisa belanja belum cukup untuk $minimum poin."
        else -> null
    }
}

fun Store.setPointPolicy(policy: PointPolicy, owner: Boolean, actor: String): Store {
    require(owner) { "Hanya owner yang dapat mengatur poin." }
    require(policy.valid()) { "Periksa nilai pengaturan poin." }
    require(draft.lines.isEmpty() && open.isEmpty()) { "Selesaikan keranjang dan Open Bill terlebih dahulu." }
    return copy(rules = rules.copy(points = policy)).log(actor,
        "Atur poin: 1 per ${money(policy.spend)}, ${money(policy.value)}/poin, min ${policy.minimum}, maks ${policy.cap}%, gabung diskon member: ${if (policy.combine) "ya" else "tidak"}")
}
