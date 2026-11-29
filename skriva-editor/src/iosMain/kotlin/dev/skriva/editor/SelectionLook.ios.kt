package dev.skriva.editor

import androidx.compose.ui.Modifier

internal actual val PlatformSelectionLook: SelectionLook = SelectionLook.Apple

internal actual fun Modifier.excludeSystemGestures(): Modifier = this
