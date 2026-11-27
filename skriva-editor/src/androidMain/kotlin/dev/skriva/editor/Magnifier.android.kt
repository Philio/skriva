package dev.skriva.editor

import androidx.compose.foundation.magnifier
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal actual fun Modifier.textMagnifier(center: () -> Offset, background: Color, border: Color): Modifier = magnifier(
    sourceCenter = { center() },
    zoom = 1.25f,
    size = DpSize(100.dp, 48.dp),
    cornerRadius = 24.dp,
    elevation = 4.dp,
)
