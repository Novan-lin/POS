package id.ombra.pos

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

// Keep the editable value in digits. Both sides of a dot map to the same cursor position.
internal object Rupiah : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val display = digits.reversed().chunked(3).joinToString(".").reversed()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                if (offset == 0) 0 else offset + display.length - digits.length - (digits.length - offset) / 3

            override fun transformedToOriginal(offset: Int): Int =
                display.take(offset).count { it != '.' }
        }
        return TransformedText(AnnotatedString(display), mapping)
    }
}
