package dev.skriva.editor

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.SystemFont

@OptIn(ExperimentalTextApi::class)
internal actual fun platformFontFamily(key: String): FontFamily {
    val name = when (key) {
        "serif" -> "Georgia"
        "monospace" -> "Menlo"
        "typewriter" -> "Courier New"
        "condensed" -> "Avenir Next Condensed"
        "script" -> "Snell Roundhand"
        "casual" -> "Chalkboard SE"
        else -> return FontFamily.Default
    }
    return FontFamily(
        SystemFont(name, FontWeight.Normal, FontStyle.Normal),
        SystemFont(name, FontWeight.Bold, FontStyle.Normal),
        SystemFont(name, FontWeight.Normal, FontStyle.Italic),
        SystemFont(name, FontWeight.Bold, FontStyle.Italic),
    )
}
