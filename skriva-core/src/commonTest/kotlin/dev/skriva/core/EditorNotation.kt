package dev.skriva.core

fun editor(build: BlocksBuilder.() -> Unit): EditorValue {
    val markers = Markers()
    val blocks = BlocksBuilder(IdSource(), markers).apply(build).blocks
    return EditorValue(
        document = Document(blocks),
        focus = markers.focus ?: error("No caret or selection marked"),
        selection = markers.selection!!,
        composition = markers.composition,
        anchor = markers.anchor,
    )
}

fun documentOf(build: BlocksBuilder.() -> Unit): Document = Document(BlocksBuilder(IdSource(), Markers()).apply(build).blocks)

fun inline(marked: String): InlineContent = parse(marked).content

fun InlineContent.render(): String = render(this, selection = null, composition = null, anchor = null)

fun EditorValue.render(): String = buildString {
    document.blocks.forEach { appendBlock(it, 0, this@render) }
}.trimEnd()

class IdSource {
    private var next = 1L
    fun next() = BlockId(next++)
}

class Markers {
    var focus: BlockId? = null
    var selection: TextRegion? = null
    var composition: TextRegion? = null
    var anchor: Position? = null
}

class BlocksBuilder(private val ids: IdSource, private val markers: Markers) {
    val blocks = mutableListOf<Block>()

    fun paragraph(text: String = "", align: TextAlign? = null, style: String? = null) {
        val id = ids.next()
        blocks += Paragraph(id, content(id, text), align, style)
    }

    fun heading(level: Int, text: String = "", align: TextAlign? = null) {
        val id = ids.next()
        blocks += Heading(id, level, content(id, text), align)
    }

    fun code(text: String = "", language: String? = null) {
        val id = ids.next()
        blocks += CodeBlock(id, content(id, text), language)
    }

    fun rule() {
        blocks += HorizontalRule(ids.next())
    }

    fun custom(type: String, vararg attrs: Pair<String, String>) {
        blocks += CustomBlock(ids.next(), type, attrs.toMap())
    }

    fun quote(build: BlocksBuilder.() -> Unit) {
        val id = ids.next()
        blocks += Blockquote(id, BlocksBuilder(ids, markers).apply(build).blocks)
    }

    fun bullets(build: ItemsBuilder.() -> Unit) {
        val id = ids.next()
        blocks += BulletList(id, ItemsBuilder(ids, markers).apply(build).items)
    }

    fun numbers(start: Int = 1, type: String? = null, build: ItemsBuilder.() -> Unit) {
        val id = ids.next()
        blocks += OrderedList(id, ItemsBuilder(ids, markers).apply(build).items, start, type)
    }

    fun tasks(build: TasksBuilder.() -> Unit) {
        val id = ids.next()
        blocks += TaskList(id, TasksBuilder(ids, markers).apply(build).items)
    }

    private fun content(id: BlockId, marked: String): InlineContent {
        val parsed = parse(marked)
        parsed.anchor?.let { markers.anchor = Position(id, it) }
        if (parsed.selection != null) {
            markers.focus = id
            markers.selection = parsed.selection
            markers.composition = parsed.composition
        }
        return parsed.content
    }
}

class ItemsBuilder(private val ids: IdSource, private val markers: Markers) {
    val items = mutableListOf<ListItem>()

    fun item(build: BlocksBuilder.() -> Unit) {
        val id = ids.next()
        items += ListItem(id, BlocksBuilder(ids, markers).apply(build).blocks)
    }
}

class TasksBuilder(private val ids: IdSource, private val markers: Markers) {
    val items = mutableListOf<TaskItem>()

    fun task(checked: Boolean = false, build: BlocksBuilder.() -> Unit) {
        val id = ids.next()
        items += TaskItem(id, BlocksBuilder(ids, markers).apply(build).blocks, checked)
    }
}

private class Parsed(val content: InlineContent, val selection: TextRegion?, val composition: TextRegion?, val anchor: Int?)

private val tags = mapOf(
    "b" to Mark.Bold,
    "i" to Mark.Italic,
    "u" to Mark.Underline,
    "s" to Mark.Strike,
    "code" to Mark.Code,
    "a" to Mark.Link("https://example.com"),
)

private fun markNamed(name: String): Mark =
    if (name.contains(':')) textStyleNamed(name) else tags.getValue(name)

private fun textStyleNamed(name: String): Mark.TextStyle = name.split('+').fold(Mark.TextStyle()) { style, part ->
    when {
        part.startsWith("f:") -> style.copy(font = part.removePrefix("f:"))
        part.startsWith("c:") -> style.copy(color = part.removePrefix("c:"))
        part.startsWith("bg:") -> style.copy(backgroundColor = part.removePrefix("bg:"))
        else -> error("Unknown text style $part")
    }
}

private fun nameOf(mark: Mark): String = if (mark is Mark.TextStyle) {
    listOfNotNull(mark.color?.let { "c:$it" }, mark.backgroundColor?.let { "bg:$it" }, mark.font?.let { "f:$it" }).joinToString("+")
} else {
    tags.entries.first { it.value == mark }.key
}

private fun parse(marked: String): Parsed {
    val text = StringBuilder()
    val open = mutableMapOf<String, Int>()
    val ranges = mutableListOf<MarkRange>()
    var selectionStart: Int? = null
    var selectionEnd: Int? = null
    var compositionStart: Int? = null
    var selection: TextRegion? = null
    var composition: TextRegion? = null
    var anchor: Int? = null
    var index = 0
    while (index < marked.length) {
        val char = marked[index]
        if (char == '<') {
            val close = marked.indexOf('>', index)
            val tag = marked.substring(index + 1, close)
            if (tag.startsWith("/")) {
                val name = tag.drop(1)
                ranges += MarkRange(open.remove(name)!!, text.length, markNamed(name))
            } else {
                open[tag] = text.length
            }
            index = close + 1
            continue
        }
        when (char) {
            '|' -> selection = TextRegion.caret(text.length)
            '[' -> selectionStart = text.length
            ']' -> selectionEnd = text.length
            '^' -> anchor = text.length
            '{' -> compositionStart = text.length
            '}' -> composition = TextRegion(compositionStart!!, text.length)
            else -> text.append(char)
        }
        index++
    }
    if (selectionStart != null && selectionEnd != null) selection = TextRegion(selectionStart, selectionEnd)
    return Parsed(InlineContent(text.toString(), ranges), selection, composition, anchor)
}

private fun render(content: InlineContent, selection: TextRegion?, composition: TextRegion?, anchor: Int?): String {
    val insertions = mutableListOf<Triple<Int, Int, String>>()
    content.marks.forEachIndexed { index, range ->
        val name = nameOf(range.mark)
        insertions += Triple(range.start, 10 + index, "<$name>")
        insertions += Triple(range.end, -10 - range.start * 1000 - index, "</$name>")
    }
    composition?.let {
        insertions += Triple(it.min, 0, "{")
        insertions += Triple(it.max, 4, "}")
    }
    selection?.let {
        if (it.collapsed) {
            insertions += Triple(it.start, 2, "|")
        } else {
            insertions += Triple(it.start, 1, "[")
            insertions += Triple(it.end, 3, "]")
        }
    }
    anchor?.let { insertions += Triple(it, 2, "^") }
    val text = StringBuilder(content.text)
    insertions.sortedWith(compareByDescending<Triple<Int, Int, String>> { it.first }.thenByDescending { it.second })
        .forEach { (offset, _, marker) -> text.insert(offset, marker) }
    return text.toString().replace("\n", "\\n")
}

private fun StringBuilder.appendBlock(block: Block, depth: Int, value: EditorValue) {
    append("  ".repeat(depth))
    val focused = block.id == value.focus
    fun quoted(content: InlineContent) =
        "\"" + render(
            content,
            value.selection.takeIf { focused },
            value.composition.takeIf { focused },
            value.anchor?.takeIf { it.block == block.id }?.offset,
        ) + "\""
    when (block) {
        is Paragraph -> append(
            listOfNotNull("paragraph", block.style?.let { "($it)" }, block.align?.name?.lowercase(), quoted(block.content)).joinToString(" "),
        )
        is Heading -> append(listOfNotNull("heading ${block.level}", block.align?.name?.lowercase(), quoted(block.content)).joinToString(" "))
        is CodeBlock -> append(listOfNotNull("codeBlock", block.language, quoted(block.content)).joinToString(" "))
        is HorizontalRule -> append("horizontalRule")
        is CustomBlock -> append((listOf("custom ${block.type}") + block.attrs.map { (key, value) -> "$key=\"$value\"" }).joinToString(" "))
        is Blockquote -> append("blockquote")
        is BulletList -> append("bulletList")
        is OrderedList -> append(
            listOfNotNull(
                "orderedList",
                "start=${block.start}".takeIf { block.start != 1 },
                block.type?.let { "type=$it" },
            ).joinToString(" "),
        )
        is TaskList -> append("taskList")
        is ListItem -> append("listItem")
        is TaskItem -> append(if (block.checked) "taskItem checked" else "taskItem")
    }
    append('\n')
    if (block is ContainerBlock) block.children.forEach { appendBlock(it, depth + 1, value) }
}
