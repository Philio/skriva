package dev.skriva.editor

import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.Modifier

internal actual val PlatformSelectionLook: SelectionLook = SelectionLook.Android

internal actual fun Modifier.excludeSystemGestures(): Modifier = systemGestureExclusion()
