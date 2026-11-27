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
import dev.skriva.core.MarkRange
import dev.skriva.core.OrderedList
import dev.skriva.core.Paragraph
import dev.skriva.core.TaskItem
import dev.skriva.core.TaskList
import dev.skriva.core.TextAlign

private var lastId = 0L

private fun id() = BlockId(++lastId)

fun document(vararg blocks: Block) = Document(blocks.toList())

fun paragraph(text: String = "", vararg marks: MarkRange, align: TextAlign? = null, style: String? = null) =
    Paragraph(id(), InlineContent(text, marks.toList()), align, style)

fun heading(level: Int, text: String, align: TextAlign? = null) = Heading(id(), level, InlineContent(text), align)

fun code(text: String, language: String? = null) = CodeBlock(id(), InlineContent(text), language)

fun divider() = HorizontalRule(id())

fun custom(type: String, vararg attrs: Pair<String, String>) = CustomBlock(id(), type, attrs.toMap())

fun quote(vararg children: Block) = Blockquote(id(), children.toList())

fun bullets(vararg items: ListItem) = BulletList(id(), items.toList())

fun numbered(vararg items: ListItem, start: Int = 1) = OrderedList(id(), items.toList(), start)

fun item(vararg children: Block) = ListItem(id(), children.toList())

fun tasks(vararg items: TaskItem) = TaskList(id(), items.toList())

fun task(checked: Boolean, vararg children: Block) = TaskItem(id(), children.toList(), checked)

fun Mark.over(start: Int, end: Int) = MarkRange(start, end, this)
