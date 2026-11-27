package dev.skriva.html

import dev.skriva.core.Document

object SkrivaHtml {

    fun write(document: Document, rules: List<HtmlBlockRule> = emptyList()): String = HtmlWriter(rules).write(document.blocks)

    fun read(html: String, fonts: Set<String> = emptySet(), rules: List<HtmlBlockRule> = emptyList(), pasted: Boolean = false): Document =
        HtmlReader(fonts, rules, pasted).read(html)

    fun isSafeLink(href: String): Boolean {
        val cleaned = href.filterNot { it == '\t' || it == '\n' || it == '\r' }.trimStart { it <= ' ' }
        val scheme = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):").find(cleaned)?.groupValues?.get(1)?.lowercase()
        return scheme == null || scheme in safeSchemes
    }
}

private val safeSchemes = setOf("http", "https", "mailto", "tel", "ftp")
