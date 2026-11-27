package dev.skriva.editor

import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

@Immutable
data class SkrivaEditorColors(
    val textColor: Color,
    val cursorColor: Color,
    val selectionColors: TextSelectionColors,
    val linkColor: Color,
    val quoteBarColor: Color,
    val codeBlockContainerColor: Color,
    val inlineCodeContainerColor: Color,
    val dividerColor: Color,
    val checkboxColor: Color,
    val checkmarkColor: Color,
    val loupeContainerColor: Color,
    val loupeBorderColor: Color,
)

@Immutable
data class SkrivaToolbarColors(
    val contentColor: Color,
    val activeContentColor: Color,
    val activeContainerColor: Color,
    val accentColor: Color,
    val separatorColor: Color,
    val menuContainerColor: Color,
    val menuContentColor: Color,
    val menuBorderColor: Color,
)

object SkrivaEditorDefaults {
    fun colors(
        content: Color,
        accent: Color,
        container: Color,
        outline: Color,
        textColor: Color = content,
        cursorColor: Color = accent,
        selectionColors: TextSelectionColors = TextSelectionColors(handleColor = accent, backgroundColor = accent.copy(alpha = 0.4f)),
        linkColor: Color = accent,
        quoteBarColor: Color = outline,
        codeBlockContainerColor: Color = content.copy(alpha = 0.06f),
        inlineCodeContainerColor: Color = content.copy(alpha = 0.1f),
        dividerColor: Color = outline,
        checkboxColor: Color = accent,
        checkmarkColor: Color = container,
        loupeContainerColor: Color = container,
        loupeBorderColor: Color = outline,
    ): SkrivaEditorColors = SkrivaEditorColors(
        textColor = textColor,
        cursorColor = cursorColor,
        selectionColors = selectionColors,
        linkColor = linkColor,
        quoteBarColor = quoteBarColor,
        codeBlockContainerColor = codeBlockContainerColor,
        inlineCodeContainerColor = inlineCodeContainerColor,
        dividerColor = dividerColor,
        checkboxColor = checkboxColor,
        checkmarkColor = checkmarkColor,
        loupeContainerColor = loupeContainerColor,
        loupeBorderColor = loupeBorderColor,
    )

    @Composable
    fun Checkbox(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        colors: SkrivaEditorColors,
        modifier: Modifier = Modifier,
    ) {
        val action = if (onCheckedChange != null) {
            Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
        } else {
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(checked)
            }
        }
        Box(modifier.size(28.dp, 24.dp).then(action), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(18.dp)) {
                val corner = CornerRadius(4.dp.toPx())
                val border = 1.5.dp.toPx()
                if (checked) drawRoundRect(colors.checkboxColor, cornerRadius = corner)
                drawRoundRect(
                    colors.checkboxColor,
                    topLeft = Offset(border / 2, border / 2),
                    size = Size(size.width - border, size.height - border),
                    cornerRadius = corner,
                    style = Stroke(border),
                )
                if (checked) {
                    val tick = Path().apply {
                        moveTo(size.width * 0.24f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.7f)
                        lineTo(size.width * 0.76f, size.height * 0.32f)
                    }
                    drawPath(tick, colors.checkmarkColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

object SkrivaToolbarDefaults {
    fun colors(
        content: Color,
        accent: Color,
        container: Color,
        outline: Color,
        contentColor: Color = content,
        activeContentColor: Color = accent,
        activeContainerColor: Color = accent.copy(alpha = 0.14f),
        accentColor: Color = accent,
        separatorColor: Color = outline,
        menuContainerColor: Color = container,
        menuContentColor: Color = content,
        menuBorderColor: Color = outline,
    ): SkrivaToolbarColors = SkrivaToolbarColors(
        contentColor = contentColor,
        activeContentColor = activeContentColor,
        activeContainerColor = activeContainerColor,
        accentColor = accentColor,
        separatorColor = separatorColor,
        menuContainerColor = menuContainerColor,
        menuContentColor = menuContentColor,
        menuBorderColor = menuBorderColor,
    )
}
