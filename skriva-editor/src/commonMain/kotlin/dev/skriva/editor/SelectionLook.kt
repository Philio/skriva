package dev.skriva.editor

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

internal enum class SelectionLook { Android, Apple }

internal expect val PlatformSelectionLook: SelectionLook

internal val LocalSelectionLook = staticCompositionLocalOf { PlatformSelectionLook }

internal expect fun Modifier.excludeSystemGestures(): Modifier
