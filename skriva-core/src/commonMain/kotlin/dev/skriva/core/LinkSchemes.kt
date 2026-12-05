package dev.skriva.core

object LinkSchemes {
    val Default: Set<String> = setOf("http", "https", "mailto", "tel")

    fun schemeOf(href: String): String? {
        val cleaned = href.filterNot { it == '\t' || it == '\n' || it == '\r' }.trimStart { it <= ' ' }
        return pattern.find(cleaned)?.groupValues?.get(1)?.lowercase()
    }

    fun allows(schemes: Set<String>?, href: String): Boolean {
        if (schemes == null) return true
        val scheme = schemeOf(href) ?: return true
        return schemes.any { it.trim().removeSuffix(":").equals(scheme, ignoreCase = true) }
    }

    private val pattern = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):")
}

fun Document.filterLinks(schemes: Set<String>?): Document {
    if (schemes == null) return this
    return mapBlocks { block ->
        if (block !is TextBlock) return@mapBlocks block
        val kept = block.content.marks.filter { range -> (range.mark as? Mark.Link)?.let { LinkSchemes.allows(schemes = schemes, href = it.href) } != false }
        if (kept.size == block.content.marks.size) block else block.withContent(block.content.copy(marks = kept))
    }
}
