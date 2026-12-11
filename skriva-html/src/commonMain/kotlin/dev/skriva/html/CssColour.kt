package dev.skriva.html

internal fun cssColour(value: String): String? {
    val (red, green, blue, alpha) = rgba(value.lowercase().removeSuffix("!important").trim()) ?: return null
    if (alpha <= 0f) return null
    if (alpha < 1f) return "rgba($red, $green, $blue, ${alpha.toString().take(5)})"
    return "#" + listOf(red, green, blue).joinToString("") { it.toString(16).padStart(2, '0') }
}

private data class Rgba(val red: Int, val green: Int, val blue: Int, val alpha: Float)

private fun rgba(value: String): Rgba? {
    named[value]?.let { return rgba(it) }
    if (value.startsWith("#")) {
        val hex = value.drop(1).takeIf { digits -> digits.all { it in HexDigits } } ?: return null
        val full = when (hex.length) {
            3, 4 -> hex.map { "$it$it" }.joinToString("")
            6, 8 -> hex
            else -> return null
        }
        val channels = full.chunked(2).map { it.toInt(16) }
        return Rgba(channels[0], channels[1], channels[2], channels.getOrNull(3)?.div(255f) ?: 1f)
    }
    val match = functional.matchEntire(value) ?: return null
    val parts = match.groupValues[1].split(',', ' ', '/').filter { it.isNotBlank() }
    if (parts.size !in 3..4) return null
    val channels = parts.take(3).map { channel(it) ?: return null }
    val alpha = parts.getOrNull(3)?.let { alpha(it) ?: return null } ?: 1f
    return Rgba(channels[0], channels[1], channels[2], alpha)
}

private fun channel(part: String): Int? =
    if (part.endsWith("%")) {
        part.dropLast(1).toFloatOrNull()?.let { (it * 2.55f + 0.5f).toInt().coerceIn(0, 255) }
    } else {
        part.toFloatOrNull()?.let { (it + 0.5f).toInt().coerceIn(0, 255) }
    }

private fun alpha(part: String): Float? =
    if (part.endsWith("%")) part.dropLast(1).toFloatOrNull()?.div(100f) else part.toFloatOrNull()

private const val HexDigits = "0123456789abcdef"

private val functional = Regex("""rgba?\((.*)\)""")

private val named = mapOf(
    "black" to "#000000",
    "white" to "#ffffff",
    "red" to "#ff0000",
    "green" to "#008000",
    "blue" to "#0000ff",
    "yellow" to "#ffff00",
    "orange" to "#ffa500",
    "purple" to "#800080",
    "gray" to "#808080",
    "grey" to "#808080",
    "silver" to "#c0c0c0",
    "maroon" to "#800000",
    "olive" to "#808000",
    "lime" to "#00ff00",
    "aqua" to "#00ffff",
    "cyan" to "#00ffff",
    "teal" to "#008080",
    "navy" to "#000080",
    "fuchsia" to "#ff00ff",
    "magenta" to "#ff00ff",
    "pink" to "#ffc0cb",
    "brown" to "#a52a2a",
)
