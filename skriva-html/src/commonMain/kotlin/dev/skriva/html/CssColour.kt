package dev.skriva.html

import dev.skriva.core.SkrivaInternalApi
import dev.skriva.core.parseCssColour

@OptIn(SkrivaInternalApi::class)
internal fun cssColour(value: String): String? {
    val (red, green, blue, alpha) = parseCssColour(value.lowercase().removeSuffix("!important")) ?: return null
    if (alpha <= 0f) return null
    if (alpha < 1f) return "rgba($red, $green, $blue, ${alpha.toString().take(5)})"
    return "#" + listOf(red, green, blue).joinToString("") { it.toString(16).padStart(2, '0') }
}
