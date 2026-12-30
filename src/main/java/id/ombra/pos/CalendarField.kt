package id.ombra.pos

import android.app.DatePickerDialog
import android.content.Context
import android.content.DialogInterface
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

fun dateLabel(date: String): String = LocalDate.parse(date).format(dateFormat)

internal fun calendarDialog(context: Context, value: String, select: (String) -> Unit): DatePickerDialog {
    val initial = if (value.isBlank()) LocalDate.now() else LocalDate.parse(value)
    return DatePickerDialog(
        context,
        R.style.OmbraCalendar,
        { _, year, month, day -> select(LocalDate.of(year, month + 1, day).toString()) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    ).apply {
        setButton(DialogInterface.BUTTON_POSITIVE, "Pilih", this)
        setButton(DialogInterface.BUTTON_NEGATIVE, "Batal", this)
    }
}

@Composable
fun CalendarField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emptyLabel: String? = null,
    select: (String) -> Unit,
) {
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val onSelect by rememberUpdatedState(select)
    if (open) {
        DisposableEffect(context) {
            val dialog = calendarDialog(context, value) { onSelect(it) }
            dialog.setOnDismissListener { open = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(
            onClick = { focus.clearFocus(); open = true },
            shape = round,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Icon(Icons.Default.DateRange, null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = muted)
                Text(if (value.isBlank()) emptyLabel ?: "Pilih tanggal" else dateLabel(value),
                    style = MaterialTheme.typography.bodyLarge, color = ink)
            }
        }
        if (emptyLabel != null && value.isNotBlank()) {
            IconButton({ select("") }) { Icon(Icons.Default.Close, "Hapus $label") }
        }
    }
}
