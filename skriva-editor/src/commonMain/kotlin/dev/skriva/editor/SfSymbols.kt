package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector

fun ImageVector.withSfSymbol(name: String): ImageVector {
    SfSymbols[this] = name
    return this
}

val ImageVector.sfSymbol: String? get() = SfSymbols[this]

private val SfSymbols = mutableMapOf<ImageVector, String>()

@Composable
internal expect fun rememberSystemIcon(icon: ImageVector): Painter?
