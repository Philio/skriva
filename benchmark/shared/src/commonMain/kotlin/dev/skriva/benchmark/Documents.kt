package dev.skriva.benchmark

import dev.skriva.core.Block
import dev.skriva.core.BlockId
import dev.skriva.core.Blockquote
import dev.skriva.core.BulletList
import dev.skriva.core.Document
import dev.skriva.core.Heading
import dev.skriva.core.InlineContent
import dev.skriva.core.ListItem
import dev.skriva.core.Mark
import dev.skriva.core.MarkRange
import dev.skriva.core.Paragraph

class Scenario(val key: String, val name: String, val blocks: Int, val mixed: Boolean)

val Scenarios = listOf(
    Scenario(key = "1k", name = "1k paragraphs", blocks = 1_000, mixed = false),
    Scenario(key = "10k", name = "10k paragraphs", blocks = 10_000, mixed = false),
    Scenario(key = "50k", name = "50k paragraphs", blocks = 50_000, mixed = false),
    Scenario(key = "10k-mixed", name = "10k mixed blocks", blocks = 10_000, mixed = true),
)

fun benchmarkDocument(blocks: Int, mixed: Boolean): Document {
    var next = 0L
    fun id() = BlockId(++next)
    fun paragraph(index: Int) = Paragraph(id = id(), content = sentence(index))
    val content = List(blocks) { index ->
        when {
            !mixed -> paragraph(index)
            index % 20 == 0 -> Heading(id = id(), level = 2, content = InlineContent(text = "Section ${index / 20 + 1}"))
            index % 7 == 0 -> BulletList(id = id(), children = List(3) { ListItem(id = id(), children = listOf(paragraph(index))) })
            index % 11 == 0 -> Blockquote(id = id(), children = listOf(paragraph(index)))
            else -> paragraph(index)
        }
    }
    return Document(blocks = content)
}

private fun sentence(index: Int): InlineContent {
    val text = "Paragraph ${index + 1} of the benchmark document, written long enough to wrap onto a second line on most phones."
    val marks = if (index % 2 == 0) listOf(MarkRange(start = 0, end = 9, mark = Mark.Bold)) else emptyList()
    return InlineContent(text = text, marks = marks)
}

internal fun Block.firstParagraphId(): BlockId? = when (this) {
    is Paragraph -> id
    is Blockquote -> children.firstNotNullOfOrNull { it.firstParagraphId() }
    is BulletList -> children.firstNotNullOfOrNull { it.firstParagraphId() }
    is ListItem -> children.firstNotNullOfOrNull { it.firstParagraphId() }
    else -> null
}
