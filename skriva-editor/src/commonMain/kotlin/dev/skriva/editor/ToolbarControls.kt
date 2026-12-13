package dev.skriva.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlin.math.min

interface SkrivaToolbarScope

internal object ToolbarScope : SkrivaToolbarScope

interface ToolbarMenuScope {
    fun close()
}

@Composable
fun SkrivaToolbarScope.ToolbarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean? = null,
) {
    val style = currentToolbarStyle()
    val on = active == true
    val action = if (active == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(value = active, enabled = enabled, role = Role.Checkbox, onValueChange = { onClick() })
    }
    Box(
        modifier
            .size(ToolbarButtonSize)
            .clip(CircleShape)
            .background(if (on) style.activeBackground else Color.Transparent)
            .then(action)
            .semantics { contentDescription = label }
            .alpha(if (enabled) 1f else DisabledAlpha),
        contentAlignment = Alignment.Center,
    ) {
        ToolbarIcon(icon, if (on) style.activeColor else style.contentColor)
    }
}

@Composable
fun SkrivaToolbarScope.ToolbarMenu(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showArrow: Boolean = true,
    stateDescription: String? = null,
    face: @Composable RowScope.(tint: Color) -> Unit,
    items: @Composable ToolbarMenuScope.() -> Unit,
) {
    val style = currentToolbarStyle()
    val toggle = remember { MenuToggle(monotonicClock()) }
    val open = toggle.open
    val tint = if (open) style.activeColor else style.contentColor
    Box(modifier) {
        Row(
            Modifier
                .height(ToolbarButtonSize)
                .defaultMinSize(minWidth = ToolbarButtonSize)
                .clip(CircleShape)
                .background(if (open) style.activeBackground else Color.Transparent)
                .clickable(enabled = enabled, role = Role.DropdownList) { toggle.tap() }
                .semantics {
                    contentDescription = label
                    stateDescription?.let { this.stateDescription = it }
                }
                .alpha(if (enabled) 1f else DisabledAlpha)
                .padding(start = 8.dp, end = if (showArrow) 2.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            face(tint)
            if (showArrow) ToolbarIcon(SkrivaIcons.ArrowDropDown, tint)
        }
        if (open) {
            val scope = remember { object : ToolbarMenuScope { override fun close() = toggle.close() } }
            val density = LocalDensity.current
            val keyboard = WindowInsets.ime.getBottom(density)
            val position = remember(density, keyboard) {
                MenuPosition(
                    margin = with(density) { MenuMargin.roundToPx() },
                    gap = with(density) { MenuGap.roundToPx() },
                    keyboard = keyboard,
                    windowExcludesKeyboard = PopupWindowExcludesKeyboard,
                )
            }
            Popup(
                popupPositionProvider = position,
                onDismissRequest = { toggle.dismiss() },
                properties = PopupProperties(focusable = false),
            ) {
                Column(
                    Modifier
                        .padding(MenuMargin)
                        .shadow(8.dp, MenuShape)
                        .background(style.menuBackground, MenuShape)
                        .border(1.dp, style.menuBorderColor, MenuShape)
                        .padding(4.dp)
                        .width(IntrinsicSize.Max),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    scope.items()
                }
            }
        }
    }
}

@Composable
fun ToolbarMenuScope.ToolbarMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    textStyle: TextStyle = TextStyle.Default,
    role: Role = Role.RadioButton,
) {
    val style = currentToolbarStyle()
    val color = if (selected) style.activeColor else style.menuContentColor
    val pick = {
        onClick()
        close()
    }
    val action = when (role) {
        Role.Checkbox -> Modifier.toggleable(value = selected, enabled = enabled, role = role) { pick() }
        Role.Button -> Modifier.clickable(enabled = enabled, role = role, onClick = pick)
        else -> Modifier.selectable(selected = selected, enabled = enabled, role = role, onClick = pick)
    }
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = MenuItemHeight)
            .clip(MenuItemShape)
            .background(if (selected) style.activeBackground else Color.Transparent)
            .then(action)
            .alpha(if (enabled) 1f else DisabledAlpha)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) ToolbarIcon(icon, if (selected) style.activeColor else style.contentColor)
        BasicText(text, style = style.menuItem.merge(textStyle).copy(color = color), softWrap = false)
    }
}

@Composable
fun ToolbarMenuScope.ToolbarSwatches(
    colours: List<String>,
    selected: String?,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 7,
) {
    val style = currentToolbarStyle()
    Column(modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        colours.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { colour ->
                    val isSelected = colour.equals(selected, ignoreCase = true)
                    val parsed = parseColour(colour)
                    val name = if (parsed == null) colour else colourName(parsed)
                    Box(
                        Modifier
                            .size(SwatchSize)
                            .clip(SwatchShape)
                            .background(parsed ?: Color.Transparent)
                            .border(
                                if (isSelected) 2.dp else 1.dp,
                                if (isSelected) style.accentColor else style.menuBorderColor,
                                SwatchShape,
                            )
                            .selectable(selected = isSelected, role = Role.RadioButton) {
                                onPick(colour)
                                close()
                            }
                            .semantics {
                                contentDescription = name
                                swatchColour = colour
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun SkrivaToolbarScope.ToolbarSeparator(modifier: Modifier = Modifier) {
    val style = currentToolbarStyle()
    Box(modifier.padding(horizontal = 6.dp).size(width = 1.dp, height = 20.dp).background(style.separatorColor))
}

@Composable
fun ToolbarIcon(icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    val system = rememberSystemIcon(icon)
    if (system == null) {
        Image(painter = rememberVectorPainter(image = icon), contentDescription = null, modifier = modifier.size(ToolbarIconSize), colorFilter = ColorFilter.tint(tint))
    } else {
        val fullSize = with(LocalDensity.current) { ToolbarIconSize.toPx() }
        val scale = remember(fullSize) { ShrinkBelowFullSize(fullSize) }
        Box(modifier.size(ToolbarIconSize).paint(painter = system, sizeToIntrinsics = false, contentScale = scale, colorFilter = ColorFilter.tint(tint)))
    }
}

private class ShrinkBelowFullSize(private val fullSize: Float) : ContentScale {
    override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
        val scale = min(1f, dstSize.minDimension / fullSize)
        return ScaleFactor(scale, scale)
    }
}

@Composable
fun SkrivaToolbarScope.ToolbarLabel(text: String, tint: Color, modifier: Modifier = Modifier) {
    BasicText(text, modifier, style = currentToolbarStyle().label.copy(color = tint), softWrap = false)
}

internal val LocalToolbarStyle = staticCompositionLocalOf<SkrivaToolbarStyle?> { null }

@Composable
internal fun currentToolbarStyle(): SkrivaToolbarStyle =
    LocalToolbarStyle.current ?: error("Toolbar controls need colours: use them inside SkrivaToolbar, SkrivaActions or ProvideToolbarStyle")

@Composable
fun ProvideToolbarStyle(
    colors: SkrivaToolbarColors,
    typography: SkrivaTypography = SkrivaTypography.Default,
    content: @Composable SkrivaToolbarScope.() -> Unit,
) {
    val style = remember(colors, typography) { toolbarStyle(colors, typography) }
    CompositionLocalProvider(LocalToolbarStyle provides style) { ToolbarScope.content() }
}

internal class MenuPosition(
    private val margin: Int,
    private val gap: Int,
    private val keyboard: Int,
    private val windowExcludesKeyboard: Boolean = false,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val start = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.left - margin
        } else {
            anchorBounds.right + margin - popupContentSize.width
        }
        val x = start.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val visibleBottom = if (windowExcludesKeyboard) windowSize.height else windowSize.height - keyboard
        val below = anchorBounds.bottom + gap - margin
        val above = anchorBounds.top - gap + margin - popupContentSize.height
        val fitsBelow = below + popupContentSize.height <= visibleBottom
        val roomBelow = visibleBottom - anchorBounds.bottom
        val opensBelow = fitsBelow || (above < 0 && roomBelow > anchorBounds.top)
        val y = if (opensBelow) below.coerceAtMost(visibleBottom - popupContentSize.height) else above
        return IntOffset(x, y.coerceAtLeast(0))
    }
}

internal expect val ToolbarButtonSize: Dp
private val ToolbarIconSize = 24.dp
private val MenuItemShape = RoundedCornerShape(6.dp)
private val MenuShape = RoundedCornerShape(10.dp)
private val SwatchShape = RoundedCornerShape(4.dp)
private val SwatchSize = 28.dp
private val MenuItemHeight = 44.dp
private val MenuMargin = 8.dp
private val MenuGap = 20.dp
private const val DisabledAlpha = 0.4f
