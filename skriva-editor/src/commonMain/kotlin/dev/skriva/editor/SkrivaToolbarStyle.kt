package dev.skriva.editor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

@Immutable
internal data class SkrivaToolbarStyle(
    val contentColor: Color,
    val activeColor: Color,
    val activeBackground: Color,
    val accentColor: Color,
    val separatorColor: Color,
    val menuBackground: Color,
    val menuContentColor: Color,
    val menuBorderColor: Color,
    val label: TextStyle,
    val menuItem: TextStyle,
)

internal fun toolbarStyle(colors: SkrivaToolbarColors, typography: SkrivaTypography): SkrivaToolbarStyle = SkrivaToolbarStyle(
    contentColor = colors.contentColor,
    activeColor = colors.activeContentColor,
    activeBackground = colors.activeContainerColor,
    accentColor = colors.accentColor,
    separatorColor = colors.separatorColor,
    menuBackground = colors.menuContainerColor,
    menuContentColor = colors.menuContentColor,
    menuBorderColor = colors.menuBorderColor,
    label = typography.toolbarLabel,
    menuItem = typography.menuItem,
)
