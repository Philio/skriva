package dev.skriva.material3

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.CheckboxColors
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox as MaterialCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import dev.skriva.editor.SkrivaEditorColors
import dev.skriva.editor.SkrivaEditorDefaults
import dev.skriva.editor.SkrivaToolbarColors
import dev.skriva.editor.SkrivaToolbarDefaults
import dev.skriva.editor.SkrivaTypography

object SkrivaMaterial3Defaults {
    @Composable
    fun Checkbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier = Modifier,
        colors: CheckboxColors = CheckboxDefaults.colors(),
    ) {
        val readOnly = if (onCheckedChange == null) {
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(checked)
            }
        } else {
            Modifier
        }
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            MaterialCheckbox(checked, onCheckedChange, modifier.then(readOnly), colors = colors)
        }
    }

    @Composable
    fun editorColors(
        textColor: Color = MaterialTheme.colorScheme.onSurface,
        cursorColor: Color = MaterialTheme.colorScheme.primary,
        selectionColors: TextSelectionColors = LocalTextSelectionColors.current,
        linkColor: Color = MaterialTheme.colorScheme.primary,
        quoteBarColor: Color = MaterialTheme.colorScheme.outlineVariant,
        codeBlockContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
        inlineCodeContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
        dividerColor: Color = MaterialTheme.colorScheme.outlineVariant,
        checkboxColor: Color = MaterialTheme.colorScheme.primary,
        checkmarkColor: Color = MaterialTheme.colorScheme.onPrimary,
        loupeContainerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        loupeBorderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    ): SkrivaEditorColors = SkrivaEditorDefaults.colors(
        content = textColor,
        accent = cursorColor,
        container = loupeContainerColor,
        outline = dividerColor,
        selectionColors = selectionColors,
        linkColor = linkColor,
        quoteBarColor = quoteBarColor,
        codeBlockContainerColor = codeBlockContainerColor,
        inlineCodeContainerColor = inlineCodeContainerColor,
        checkboxColor = checkboxColor,
        checkmarkColor = checkmarkColor,
        loupeBorderColor = loupeBorderColor,
    )

    @Composable
    fun toolbarColors(
        contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        activeContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        activeContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        accentColor: Color = MaterialTheme.colorScheme.primary,
        separatorColor: Color = MaterialTheme.colorScheme.outlineVariant,
        menuContainerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
        menuContentColor: Color = MaterialTheme.colorScheme.onSurface,
        menuBorderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    ): SkrivaToolbarColors = SkrivaToolbarDefaults.colors(
        content = menuContentColor,
        accent = accentColor,
        container = menuContainerColor,
        outline = separatorColor,
        contentColor = contentColor,
        activeContentColor = activeContentColor,
        activeContainerColor = activeContainerColor,
        menuBorderColor = menuBorderColor,
    )

    @Composable
    fun typography(base: SkrivaTypography = SkrivaTypography.Default): SkrivaTypography {
        val material = MaterialTheme.typography
        return remember(base, material) {
            base.copy(
                body = base.body.copy(fontFamily = base.body.fontFamily ?: material.bodyLarge.fontFamily),
                headings = base.headings.map { it.copy(text = it.text.copy(fontFamily = it.text.fontFamily ?: material.headlineMedium.fontFamily)) },
                toolbarLabel = base.toolbarLabel.copy(fontFamily = base.toolbarLabel.fontFamily ?: material.labelLarge.fontFamily),
                menuItem = base.menuItem.copy(fontFamily = base.menuItem.fontFamily ?: material.labelLarge.fontFamily),
            )
        }
    }
}
