package dev.skriva.html

import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.CodeBlock
import dev.skriva.core.CustomBlock
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.HorizontalRule
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign
import com.fleeksoft.ksoup.Ksoup
import com.fleeksoft.ksoup.nodes.Element
import com.fleeksoft.ksoup.nodes.Node
import com.fleeksoft.ksoup.nodes.TextNode

internal class HtmlReader(fonts: Set<String>, rules: List<HtmlBlockRule>, private val pasted: Boolean) {
    private val fonts = fonts.associateBy { it.lowercase() }
    private val rules = rules.flatMap { rule -> rule.tags.map { it.lowercase() to rule } }.groupBy({ it.first }, { it.second })
    private var lastId = 0L

    fun read(html: String): Document = Document(blocksOf(Ksoup.parse(html).body(), Style()))

    private fun id() = BlockId(++lastId)

    private fun blocksOf(element: Element, style: Style): List<Block> {
        val sink = Sink()
        element.childNodes().forEach { collect(it, sink, style) }
        sink.endLine(keepEmpty = false)
        return sink.blocks
    }

    private fun collect(node: Node, sink: Sink, style: Style) {
        when (node) {
            is TextNode -> sink.text(node.getWholeText(), style)
            is Element -> element(node, sink, style)
            else -> Unit
        }
    }

    private fun element(element: Element, sink: Sink, inherited: Style) {
        val tag = element.normalName()
        customBlock(element, tag)?.let {
            sink.add(it)
            return
        }
        if (tag in skipped) return
        val style = inherited.with(element)
        when {
            tag == "br" -> sink.lineBreak()
            tag == "hr" -> sink.add(HorizontalRule(id()))
            tag == "pre" -> sink.add(CodeBlock(id(), InlineContent(preformatted(element)), languageOf(element)))
            tag == "ul" || tag == "ol" || tag == "menu" -> list(element, style)?.let(sink::add)
            tag == "blockquote" -> blocksOf(element, style).takeIf { it.isNotEmpty() }?.let { sink.add(Blockquote(id(), it)) }
            tag == "p" || tag in headings -> {
                sink.endLine(keepEmpty = false)
                val outer = sink.kind
                val level = headings[tag]
                val named = element.attr("data-style").trim().takeIf { level == null && it.isNotEmpty() }
                sink.kind = Kind(level, alignOf(element) ?: outer.align, named)
                sink.startLine()
                element.childNodes().forEach { collect(it, sink, style) }
                sink.endLine(keepEmpty = true)
                sink.kind = outer
            }
            tag in blocks || (tag !in inline && element.isBlock()) -> {
                sink.endLine(keepEmpty = false)
                val outer = sink.kind
                sink.kind = Kind(outer.level, alignOf(element) ?: outer.align, outer.style)
                element.childNodes().forEach { collect(it, sink, style) }
                sink.endLine(keepEmpty = false)
                sink.kind = outer
            }
            else -> element.childNodes().forEach { collect(it, sink, style) }
        }
    }

    private fun customBlock(element: Element, tag: String): CustomBlock? {
        val candidates = rules[tag].orEmpty()
        val untyped = tag != "div" || !element.hasAttr("data-type")
        if (candidates.isEmpty() && untyped) return null
        val attributes = element.attributes().associate { it.key to it.value }
        candidates.firstNotNullOfOrNull { rule -> rule.read(HtmlElement(tag, attributes))?.let { CustomBlock(id(), rule.type, it) } }
            ?.let { return it }
        val type = attributes["data-type"]?.takeIf { !untyped && it.isNotEmpty() && element.isEmptyElement() } ?: return null
        val attrs = attributes.filterKeys { it.startsWith("data-") && it != "data-type" }.mapKeys { (key, _) -> key.fromDataAttribute() }
        return CustomBlock(id(), type, attrs)
    }

    private fun Element.isEmptyElement(): Boolean = childNodes().all { it is TextNode && it.getWholeText().isBlank() }

    private fun list(element: Element, style: Style): Block? {
        val entries = element.children().filter { it.normalName() == "li" }
        val taskList = element.attr("data-type") == "taskList" ||
            entries.isNotEmpty() && entries.all { it.leadingCheckbox() != null }
        val items = mutableListOf<Pair<Boolean, MutableList<Block>>>()
        element.children().forEach { child ->
            when (child.normalName()) {
                "li" -> {
                    val content = if (taskList) child.children().firstOrNull { it.normalName() == "div" } ?: child else child
                    val checked = child.attr("data-checked").let { it == "true" || it == "" && child.hasAttr("data-checked") } ||
                        child.leadingCheckbox()?.hasAttr("checked") == true
                    items += checked to blocksOf(content, style).toMutableList()
                }
                "ul", "ol", "menu" -> list(child, style)?.let { nested ->
                    if (items.isEmpty()) items += false to mutableListOf()
                    items.last().second += nested
                }
            }
        }
        if (items.isEmpty()) return null
        val children = items.map { (checked, blocks) ->
            val content = if (blocks.firstOrNull() is Paragraph) blocks else listOf(Paragraph(id())) + blocks
            if (taskList) TaskItem(id(), content, checked) else ListItem(id(), content)
        }
        return when {
            taskList -> TaskList(id(), children.filterIsInstance<TaskItem>())
            element.normalName() == "ol" -> OrderedList(
                id(),
                children.filterIsInstance<ListItem>(),
                start = element.attr("start").trim().toIntOrNull() ?: 1,
                type = element.attr("type").takeIf { it in listTypes },
            )
            else -> BulletList(id(), children.filterIsInstance<ListItem>())
        }
    }

    private fun Element.leadingCheckbox(): Element? =
        children().firstOrNull()?.takeIf { it.normalName() == "input" && it.attr("type").equals("checkbox", ignoreCase = true) }
            ?: children().firstOrNull()?.takeIf { it.normalName() == "label" }?.leadingCheckbox()

    private fun preformatted(element: Element): String = buildString {
        fun walk(node: Node) {
            when (node) {
                is TextNode -> append(node.getWholeText())
                is Element -> if (node.normalName() == "br") append('\n') else node.childNodes().forEach(::walk)
                else -> Unit
            }
        }
        element.childNodes().forEach(::walk)
    }

    private fun languageOf(element: Element): String? =
        (element.classNames() + element.children().flatMap { it.classNames() })
            .firstOrNull { it.startsWith("language-") || it.startsWith("lang-") }
            ?.substringAfter('-')
            ?.takeIf { it.isNotEmpty() }

    private fun alignOf(element: Element): TextAlign? {
        val value = cssOf(element)["text-align"] ?: element.attr("align").lowercase().takeIf { it.isNotEmpty() }
        return when (value) {
            "center" -> TextAlign.Center
            "right", "end" -> TextAlign.Right
            "justify" -> TextAlign.Justify
            "left", "start" -> TextAlign.Left
            else -> null
        }
    }

    private fun Style.with(element: Element): Style {
        var style = when (element.normalName()) {
            "b", "strong" -> copy(bold = true)
            "i", "em", "cite", "var", "dfn" -> copy(italic = true)
            "u", "ins" -> copy(underline = true)
            "s", "strike", "del" -> copy(strike = true)
            "code", "kbd", "samp", "tt" -> copy(code = true)
            "a" -> copy(link = safeHref(element.attr("href")) ?: link)
            "mark" -> copy(background = "#ffff00")
            "font" -> copy(
                color = element.attr("color").takeIf { it.isNotEmpty() }?.let(::cssColour) ?: color,
                font = element.attr("face").takeIf { it.isNotEmpty() }?.let(::fontOf) ?: font,
            )
            else -> this
        }
        val css = cssOf(element)
        css["font-weight"]?.let { weight ->
            style = style.copy(bold = weight == "bold" || weight == "bolder" || (weight.toIntOrNull() ?: 0) >= 600)
        }
        css["font-style"]?.let { style = style.copy(italic = it == "italic" || it == "oblique") }
        (css["text-decoration-line"] ?: css["text-decoration"])?.let { decoration ->
            if ("underline" in decoration) style = style.copy(underline = true)
            if ("line-through" in decoration) style = style.copy(strike = true)
        }
        css["color"]?.let { style = style.copy(color = cssColour(it)) }
        (css["background-color"] ?: css["background"])?.let { style = style.copy(background = cssColour(it)) }
        css["font-family"]?.let { style = style.copy(font = fontOf(it)) }
        return style
    }

    private fun fontOf(families: String): String? =
        families.split(',').map { it.trim().trim('"', '\'').lowercase() }.firstNotNullOfOrNull { fonts[it] }

    private fun cssOf(element: Element): Map<String, String> =
        element.attr("style").split(';').mapNotNull { declaration ->
            val name = declaration.substringBefore(':', "").trim().lowercase()
            val value = declaration.substringAfter(':', "").trim().lowercase()
            (name to value).takeIf { name.isNotEmpty() && value.isNotEmpty() }
        }.toMap()

    private fun safeHref(href: String): String? = href.trim().takeIf { it.isNotEmpty() && SkrivaHtml.isSafeLink(it) }

    private data class Kind(val level: Int?, val align: TextAlign?, val style: String? = null)

    private data class Style(
        val bold: Boolean = false,
        val italic: Boolean = false,
        val underline: Boolean = false,
        val strike: Boolean = false,
        val code: Boolean = false,
        val link: String? = null,
        val color: String? = null,
        val background: String? = null,
        val font: String? = null,
    ) {
        fun marks(pasted: Boolean): List<Mark> {
            val background = background.takeUnless { pasted && it == "#ffffff" }
            val color = color.takeUnless { pasted && it == "#000000" && background == null }
            return listOfNotNull(
                Mark.Bold.takeIf { bold },
                Mark.Italic.takeIf { italic },
                Mark.Underline.takeIf { underline },
                Mark.Strike.takeIf { strike },
                Mark.Code.takeIf { code },
                link?.let { Mark.Link(it) },
                Mark.TextStyle(color, background, font).takeIf { color != null || background != null || font != null },
            )
        }
    }

    private class Run(val start: Int, val end: Int, val style: Style)

    private class Line(val kind: Kind, val afterBreak: Boolean) {
        val text = StringBuilder()
        val runs = mutableListOf<Run>()
    }

    private inner class Sink {
        val blocks = mutableListOf<Block>()
        var kind = Kind(null, null)
        private var line: Line? = null

        fun startLine() {
            line = Line(kind, afterBreak = false)
        }

        fun text(raw: String, style: Style) {
            val current = line ?: Line(kind, afterBreak = false).also { line = it }
            var text = raw.replace(collapsible, " ")
            if (current.text.isEmpty() || current.text.last() == ' ') text = text.trimStart(' ')
            if (text.isEmpty()) return
            text = text.replace(' ', ' ')
            val start = current.text.length
            current.text.append(text)
            current.runs += Run(start, current.text.length, style)
        }

        fun lineBreak() {
            line = line ?: Line(kind, afterBreak = false)
            endLine(keepEmpty = true)
            line = Line(kind, afterBreak = true)
        }

        fun add(block: Block) {
            endLine(keepEmpty = false)
            blocks += block
        }

        fun endLine(keepEmpty: Boolean) {
            val finished = line ?: return
            line = null
            val text = finished.text.trimEnd(' ').toString()
            if (text.isEmpty() && (!keepEmpty || finished.afterBreak)) return
            val content = finished.runs.fold(InlineContent(text)) { content, run ->
                run.style.marks(pasted).fold(content) { marked, mark -> marked.addMark(run.start, minOf(run.end, text.length), mark) }
            }
            val level = finished.kind.level
            blocks += if (level != null) {
                Heading(id(), level, content, finished.kind.align)
            } else {
                Paragraph(id(), content, finished.kind.align, finished.kind.style)
            }
        }
    }
}

private val collapsible = Regex("[ \t\n\r\u000C]+")

private val headings = (1..6).associateBy { "h$it" }

private val skipped = setOf(
    "script", "style", "head", "title", "meta", "link", "template", "noscript", "iframe", "object", "embed",
    "svg", "math", "img", "picture", "video", "audio", "canvas", "input", "button", "select", "textarea", "option",
)

private val blocks = setOf(
    "div", "section", "article", "header", "footer", "main", "nav", "aside", "figure", "figcaption", "address",
    "center", "dl", "dt", "dd", "details", "summary", "form", "fieldset", "table", "caption", "thead", "tbody",
    "tfoot", "tr", "td", "th", "li", "body",
)

private val inline = setOf(
    "span", "a", "label", "font", "small", "big", "sub", "sup", "abbr", "q", "time", "bdi", "bdo", "b", "strong", "i",
    "em", "cite", "var", "dfn", "u", "ins", "s", "strike", "del", "code", "kbd", "samp", "tt", "mark",
)

private val listTypes = setOf("a", "A", "i", "I")
