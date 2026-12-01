package dev.skriva.editor

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

internal expect fun Modifier.textMagnifier(center: () -> Offset): Modifier
