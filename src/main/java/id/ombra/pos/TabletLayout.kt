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
