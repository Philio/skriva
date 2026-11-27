package dev.skriva.editor

import dev.skriva.core.Document
import dev.skriva.html.HtmlBlockRule
import dev.skriva.html.SkrivaHtml

fun SkrivaHtml.write(document: Document, config: SkrivaConfig): String = write(document, config.htmlRules)

fun SkrivaHtml.read(html: String, config: SkrivaConfig): Document = read(html, config.fontKeys, config.htmlRules)

internal val SkrivaConfig.blockTypes: Map<String, SkrivaBlockType>
    get() = extensions.flatMap { it.blocks }.associateBy { it.type }

internal val SkrivaConfig.htmlRules: List<HtmlBlockRule>
    get() = blockTypes.values.mapNotNull { it.html }

internal val SkrivaConfig.fontKeys: Set<String>
    get() = fonts.map { it.key }.toSet()
