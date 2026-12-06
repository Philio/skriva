package dev.skriva.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.skriva.core.LinkSchemes
import dev.skriva.core.insertLink
import dev.skriva.core.link
import dev.skriva.core.setLink

@Composable
internal fun LinkDialog(state: SkrivaEditorState, labels: ResolvedSkrivaLabels, linkSchemes: Set<String>?, onDismiss: () -> Unit) {
    val value = remember { state.value }
    val selected = value.anchor != null || !value.selection.collapsed
    val existing = if (selected) value.link else null
    var text by remember { mutableStateOf("") }
    var address by remember { mutableStateOf(existing.orEmpty()) }
    val firstField = remember { FocusRequester() }
    Dialog(onDismissRequest = onDismiss) {
        val style = currentToolbarStyle()
        Column(
            Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .background(style.menuBackground, DialogShape)
                .border(1.dp, style.menuBorderColor, DialogShape)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BasicText(
                if (existing != null) labels.editLink else labels.addLink,
                style = style.menuItem.merge(DialogHeadline).copy(color = style.menuContentColor),
            )
            if (!selected) LinkField(labels.linkText, text, Modifier.focusRequester(firstField)) { text = it }
            LinkField(labels.link, address, if (selected) Modifier.focusRequester(firstField) else Modifier, KeyboardType.Uri) { address = it }
            Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existing != null) {
                    DialogAction(labels.removeLink) {
                        state.edit { it.setLink(null) }
                        onDismiss()
                    }
                }
                DialogAction(label = labels.cancel, onClick = onDismiss)
                val href = withScheme(address.trim())
                DialogAction(label = labels.apply, enabled = address.isNotBlank() && LinkSchemes.allows(schemes = linkSchemes, href = href)) {
                    state.edit { if (selected) it.setLink(href) else it.insertLink(text.ifBlank { address.trim() }, href) }
                    onDismiss()
                }
            }
        }
        LaunchedEffect(Unit) { firstField.requestFocus() }
    }
}

@Composable
private fun LinkField(label: String, value: String, modifier: Modifier, keyboardType: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    val style = currentToolbarStyle()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BasicText(label, style = style.menuItem.merge(FieldLabel).copy(color = style.menuContentColor))
        BasicTextField(
            value,
            onChange,
            modifier = modifier
                .fillMaxWidth()
                .border(1.dp, style.menuBorderColor, FieldShape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics { contentDescription = label },
            textStyle = style.menuItem.merge(FieldText).copy(color = style.menuContentColor),
            singleLine = true,
            cursorBrush = SolidColor(style.accentColor),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        )
    }
}

@Composable
private fun DialogAction(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val style = currentToolbarStyle()
    BasicText(
        label,
        style = style.menuItem.copy(color = style.accentColor, fontWeight = FontWeight.Medium),
        modifier = Modifier
            .clip(FieldShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

internal fun withScheme(address: String): String = when {
    LinkSchemes.schemeOf(address) != null -> address
    address.startsWith("//") -> "https:$address"
    RelativeStarts.any { address.startsWith(it) } -> address
    else -> "https://$address"
}

private val RelativeStarts = listOf("/", "#", "?", "./", "../")

private val DialogShape = RoundedCornerShape(16.dp)
private val FieldShape = RoundedCornerShape(8.dp)

private val DialogHeadline = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp, fontWeight = FontWeight.Normal)
private val FieldLabel = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp, fontWeight = FontWeight.Normal)
private val FieldText = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp, fontWeight = FontWeight.Normal)
