package id.ombra.pos

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

/** Keep whole category buttons visible, including the selection when it fits. */
@Composable
fun CategoryBar(categories: List<String>, current: String, select: (String) -> Unit) {
    SubcomposeLayout(Modifier.fillMaxWidth()) { bounds ->
        val gap = 8.dp.roundToPx()
        val width = bounds.maxWidth
        fun chip(i: Int) =
            subcompose(i) {
                    val label = categories[i]
                    val active = label == current
                    TextButton(
                        onClick = { select(label) },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { selected = active },
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        shape = round,
                        colors =
                            ButtonDefaults.textButtonColors(
                                containerColor =
                                    if (active) mint
                                    else androidx.compose.ui.graphics.Color.Transparent,
                                contentColor = if (active) forest else muted,
                            ),
                    ) {
                        Text(label, maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                }
                .single()
                .measure(Constraints())

        val buttons = mutableMapOf<Int, Placeable>()
        var used = 0
        for (i in categories.indices) {
            val button = chip(i)
            buttons[i] = button
            used += button.width + if (i == 0) 0 else gap
            if (used > width) break
        }
        val overflow =
            if (used > width)
                subcompose("more") { PickMenu("Lainnya", categories, select) }
                    .single()
                    .measure(Constraints(maxWidth = width))
            else null

        val active = categories.indexOf(current).coerceAtLeast(0)
        val indices =
            visibleCategories(
                buttons.values.map { it.width },
                active,
                buttons.getOrPut(active) { chip(active) }.width,
                width,
                gap,
                overflow?.width ?: 0,
            )
        if (indices.isEmpty()) {
            val only =
                subcompose("picker") { PickMenu(current, categories, select) }
                    .single()
                    .measure(Constraints(maxWidth = width))
            layout(width, only.height) { only.placeRelative(0, 0) }
        } else {
            val visible = indices.map { buttons.getValue(it) }
            val height = maxOf(visible.maxOf { it.height }, overflow?.height ?: 0)
            layout(width, height) {
                var x = 0
                visible.forEach {
                    it.placeRelative(x, (height - it.height) / 2)
                    x += it.width + gap
                }
                overflow?.placeRelative(width - overflow.width, (height - overflow.height) / 2)
            }
        }
    }
}
