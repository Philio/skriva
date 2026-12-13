package dev.skriva.editor

import androidx.compose.runtime.Composable
import dev.skriva.editor.resources.Res
import dev.skriva.editor.resources.checked
import dev.skriva.editor.resources.not_checked
import org.jetbrains.compose.resources.stringResource

@Composable
internal actual fun checkboxStateDescription(checked: Boolean): String? =
    stringResource(if (checked) Res.string.checked else Res.string.not_checked)
