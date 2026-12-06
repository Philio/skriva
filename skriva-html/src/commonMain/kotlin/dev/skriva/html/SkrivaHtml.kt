package dev.skriva.html

import dev.skriva.core.Document
import dev.skriva.core.LinkSchemes
import dev.skriva.core.filterLinks

object SkrivaHtml {

    fun write(document: Document, rules: List<HtmlBlockRule> = emptyList(), linkSchemes: Set<String>? = LinkSchemes.Default): String =
        HtmlWriter(rules).write(document.filterLinks(linkSchemes).blocks)

    fun read(
        html: String,
        fonts: Set<String> = emptySet(),
        rules: List<HtmlBlockRule> = emptyList(),
        pasted: Boolean = false,
        linkSchemes: Set<String>? = LinkSchemes.Default,
    ): Document = HtmlReader(fonts, rules, pasted).read(html).filterLinks(linkSchemes)
}
