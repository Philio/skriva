package dev.skriva.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily

@Immutable
data class SkrivaFont(val key: String, val label: String, val family: FontFamily)

object SkrivaFonts {
    val Defaults: List<SkrivaFont> by lazy {
        listOf(
            "serif" to "Serif",
            "monospace" to "Monospace",
            "typewriter" to "Typewriter",
            "condensed" to "Condensed",
            "script" to "Script",
            "casual" to "Casual",
        ).map { (key, label) -> SkrivaFont(key, label, platformFontFamily(key)) }
    }
}

internal expect fun platformFontFamily(key: String): FontFamily
