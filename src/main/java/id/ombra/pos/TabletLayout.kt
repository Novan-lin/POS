package id.ombra.pos

data class TabletLayout(val dual: Boolean, val labels: Boolean, val cartWidth: Int)

fun tabletLayout(width: Int, scale: Float, collapsed: Boolean): TabletLayout {
    val extra = ((scale - 1f).coerceIn(0f, 1f) * 200).toInt()
    val dual = width >= 840 + extra
    return TabletLayout(
        dual,
        dual && width >= 1090 + extra && !collapsed,
        (width * .35f).toInt().coerceIn(330 + extra / 2, 480),
    )
}

// Widths include the first overflowing chip. Reserve a gap before the menu too.
fun visibleCategories(
    widths: List<Int>,
    active: Int,
    activeWidth: Int,
    width: Int,
    gap: Int,
    menuWidth: Int,
): List<Int> {
    if (menuWidth == 0) return widths.indices.toList()
    var remaining = width - menuWidth
    val visible = mutableListOf<Int>()
    for ((index, size) in widths.withIndex()) {
        if (remaining < size + gap) break
        visible.add(index)
        remaining -= size + gap
    }
    if (active !in visible) {
        while (visible.isNotEmpty() && remaining < activeWidth + gap) {
            remaining += widths[visible.removeAt(visible.lastIndex)] + gap
        }
        if (remaining >= activeWidth + gap) visible.add(active)
    }
    return visible
}
