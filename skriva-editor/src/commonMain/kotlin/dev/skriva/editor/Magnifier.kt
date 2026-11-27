package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color

internal expect fun Modifier.textMagnifier(center: () -> Offset, background: Color, border: Color): Modifier
