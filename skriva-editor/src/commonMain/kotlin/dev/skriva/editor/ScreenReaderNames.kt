package dev.skriva.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import dev.skriva.editor.resources.Res
import dev.skriva.editor.resources.colour_black
import dev.skriva.editor.resources.colour_blue
import dev.skriva.editor.resources.colour_dark_blue
import dev.skriva.editor.resources.colour_dark_green
import dev.skriva.editor.resources.colour_dark_grey
import dev.skriva.editor.resources.colour_dark_orange
import dev.skriva.editor.resources.colour_dark_purple
import dev.skriva.editor.resources.colour_dark_red
import dev.skriva.editor.resources.colour_dark_yellow
import dev.skriva.editor.resources.colour_green
import dev.skriva.editor.resources.colour_grey
import dev.skriva.editor.resources.colour_light_blue
import dev.skriva.editor.resources.colour_light_green
import dev.skriva.editor.resources.colour_light_grey
import dev.skriva.editor.resources.colour_light_orange
import dev.skriva.editor.resources.colour_light_purple
import dev.skriva.editor.resources.colour_light_red
import dev.skriva.editor.resources.colour_light_yellow
import dev.skriva.editor.resources.colour_orange
import dev.skriva.editor.resources.colour_purple
import dev.skriva.editor.resources.colour_red
import dev.skriva.editor.resources.colour_very_dark_blue
import dev.skriva.editor.resources.colour_very_dark_green
import dev.skriva.editor.resources.colour_very_dark_orange
import dev.skriva.editor.resources.colour_very_dark_purple
import dev.skriva.editor.resources.colour_very_dark_red
import dev.skriva.editor.resources.colour_very_dark_yellow
import dev.skriva.editor.resources.colour_very_light_blue
import dev.skriva.editor.resources.colour_very_light_green
import dev.skriva.editor.resources.colour_very_light_orange
import dev.skriva.editor.resources.colour_very_light_purple
import dev.skriva.editor.resources.colour_very_light_red
import dev.skriva.editor.resources.colour_very_light_yellow
import dev.skriva.editor.resources.colour_white
import dev.skriva.editor.resources.colour_yellow
import kotlin.math.hypot
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal val SwatchColour = SemanticsPropertyKey<String>("SwatchColour")

internal var SemanticsPropertyReceiver.swatchColour by SwatchColour

@Composable
internal fun colourName(colour: Color): String = stringResource(colourNameOf(colour))

@Composable
internal expect fun checkboxStateDescription(checked: Boolean): String?

internal fun colourNameOf(colour: Color): StringResource {
    val lab = colour.copy(alpha = 1f).convert(ColorSpaces.Oklab)
    val grey = lab.chroma < GreyChroma
    return NamedColours.filter { it.grey == grey }.minBy { it.distanceTo(lab) }.name
}

private class NamedColour(colour: Color, val name: StringResource) {
    private val lab = colour.convert(ColorSpaces.Oklab)
    val grey = lab.chroma < GreyChroma

    fun distanceTo(other: Color): Float {
        val l = lab.red - other.red
        val a = lab.green - other.green
        val b = lab.blue - other.blue
        return l * l + a * a + b * b
    }
}

private val Color.chroma: Float get() = hypot(green, blue)

private const val GreyChroma = 0.02f

private val NamedColours = listOf(
    NamedColour(Color(0xFF000000), Res.string.colour_black),
    NamedColour(Color(0xFF444444), Res.string.colour_dark_grey),
    NamedColour(Color(0xFF888888), Res.string.colour_grey),
    NamedColour(Color(0xFFBBBBBB), Res.string.colour_light_grey),
    NamedColour(Color(0xFFFFFFFF), Res.string.colour_white),
    NamedColour(Color(0xFF5C0000), Res.string.colour_very_dark_red),
    NamedColour(Color(0xFFA10000), Res.string.colour_dark_red),
    NamedColour(Color(0xFFE60000), Res.string.colour_red),
    NamedColour(Color(0xFFFF0000), Res.string.colour_red),
    NamedColour(Color(0xFFF06666), Res.string.colour_light_red),
    NamedColour(Color(0xFFFACCCC), Res.string.colour_very_light_red),
    NamedColour(Color(0xFF663D00), Res.string.colour_very_dark_orange),
    NamedColour(Color(0xFFB26B00), Res.string.colour_dark_orange),
    NamedColour(Color(0xFFFF9900), Res.string.colour_orange),
    NamedColour(Color(0xFFFFC266), Res.string.colour_light_orange),
    NamedColour(Color(0xFFFFEBCC), Res.string.colour_very_light_orange),
    NamedColour(Color(0xFF666600), Res.string.colour_very_dark_yellow),
    NamedColour(Color(0xFFB2B200), Res.string.colour_dark_yellow),
    NamedColour(Color(0xFFFFFF00), Res.string.colour_yellow),
    NamedColour(Color(0xFFFFFF66), Res.string.colour_light_yellow),
    NamedColour(Color(0xFFFFFFCC), Res.string.colour_very_light_yellow),
    NamedColour(Color(0xFF003700), Res.string.colour_very_dark_green),
    NamedColour(Color(0xFF006100), Res.string.colour_dark_green),
    NamedColour(Color(0xFF008A00), Res.string.colour_green),
    NamedColour(Color(0xFF00FF00), Res.string.colour_green),
    NamedColour(Color(0xFF66B966), Res.string.colour_light_green),
    NamedColour(Color(0xFFCCE8CC), Res.string.colour_very_light_green),
    NamedColour(Color(0xFF002966), Res.string.colour_very_dark_blue),
    NamedColour(Color(0xFF0047B2), Res.string.colour_dark_blue),
    NamedColour(Color(0xFF0066CC), Res.string.colour_blue),
    NamedColour(Color(0xFF0000FF), Res.string.colour_blue),
    NamedColour(Color(0xFF66A3E0), Res.string.colour_light_blue),
    NamedColour(Color(0xFFCCE0F5), Res.string.colour_very_light_blue),
    NamedColour(Color(0xFF3D1466), Res.string.colour_very_dark_purple),
    NamedColour(Color(0xFF6B24B2), Res.string.colour_dark_purple),
    NamedColour(Color(0xFF9933FF), Res.string.colour_purple),
    NamedColour(Color(0xFFC285FF), Res.string.colour_light_purple),
    NamedColour(Color(0xFFEBD6FF), Res.string.colour_very_light_purple),
)
