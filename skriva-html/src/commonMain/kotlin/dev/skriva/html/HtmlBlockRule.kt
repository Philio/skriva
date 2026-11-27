package dev.skriva.html

data class HtmlElement(val tag: String, val attributes: Map<String, String>)

interface HtmlBlockRule {
    val type: String
    val tags: Set<String>
    fun write(attrs: Map<String, String>): HtmlElement
    fun read(element: HtmlElement): Map<String, String>?
}

internal fun String.toDataAttribute(): String = buildString {
    append("data-")
    this@toDataAttribute.forEach { char -> if (char.isUpperCase()) append('-').append(char.lowercaseChar()) else append(char) }
}

internal fun String.fromDataAttribute(): String =
    removePrefix("data-").split('-').mapIndexed { index, part -> if (index == 0) part else part.replaceFirstChar(Char::uppercaseChar) }.joinToString("")
