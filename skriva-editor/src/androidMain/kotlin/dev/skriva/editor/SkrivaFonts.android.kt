package dev.skriva.editor

import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

internal actual fun platformFontFamily(key: String): FontFamily {
    val name = DeviceFontFamilyName(
        when (key) {
            "serif" -> "serif"
            "monospace" -> "monospace"
            "typewriter" -> "serif-monospace"
            "condensed" -> "sans-serif-condensed"
            "script" -> "cursive"
            "casual" -> "casual"
            else -> "sans-serif"
        },
    )
    return FontFamily(
        Font(name, FontWeight.Normal, FontStyle.Normal),
        Font(name, FontWeight.Bold, FontStyle.Normal),
        Font(name, FontWeight.Normal, FontStyle.Italic),
        Font(name, FontWeight.Bold, FontStyle.Italic),
    )
}
