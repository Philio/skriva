package dev.skriva.editor

import androidx.compose.runtime.staticCompositionLocalOf

internal enum class SelectionLook { Android, Apple }

internal expect val PlatformSelectionLook: SelectionLook

internal val LocalSelectionLook = staticCompositionLocalOf { PlatformSelectionLook }
