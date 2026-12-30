package id.ombra.pos

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class RupiahTest {
    @Test fun formatsAmountsAndPreservesCursorWhenEditing() {
        for (expected in listOf("", "0", "99", "999", "1.000", "10.000", "100.000", "1.234.567", "999.999.999.999")) {
            val digits = expected.replace(".", "")
            val result = Rupiah.filter(AnnotatedString(digits))
            assertEquals(expected, result.text.text)
            val map = result.offsetMapping
            for (i in 0..digits.length)
                assertEquals(i, map.transformedToOriginal(map.originalToTransformed(i)))
            for (i in 0..expected.length)
                assertEquals(expected.take(i).replace(".", "").length, map.transformedToOriginal(i))
        }
    }
}
