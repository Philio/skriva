package dev.skriva.core

import kotlin.jvm.JvmInline

data class Document(val blocks: List<Block>)

@JvmInline
value class BlockId(val value: Long)

sealed interface Block {
    val id: BlockId
}

sealed interface TextBlock : Block {
    val content: InlineContent
}

sealed interface ContainerBlock : Block {
    val children: List<Block>
}

enum class TextAlign { Left, Center, Right, Justify }

data class Paragraph(
    override val id: BlockId,
    override val content: InlineContent = InlineContent(),
    val align: TextAlign? = null,
    val style: String? = null,
) : TextBlock

data class Heading(
    override val id: BlockId,
    val level: Int,
    override val content: InlineContent = InlineContent(),
    val align: TextAlign? = null,
) : TextBlock

data class CodeBlock(
    override val id: BlockId,
    override val content: InlineContent = InlineContent(),
    val language: String? = null,
) : TextBlock

data class HorizontalRule(override val id: BlockId) : Block

data class CustomBlock(override val id: BlockId, val type: String, val attrs: Map<String, String> = emptyMap()) : Block

data class Blockquote(override val id: BlockId, override val children: List<Block>) : ContainerBlock

data class BulletList(override val id: BlockId, override val children: List<ListItem>) : ContainerBlock

data class OrderedList(
    override val id: BlockId,
    override val children: List<ListItem>,
    val start: Int = 1,
    val type: String? = null,
) : ContainerBlock

data class TaskList(override val id: BlockId, override val children: List<TaskItem>) : ContainerBlock

data class ListItem(override val id: BlockId, override val children: List<Block>) : ContainerBlock

data class TaskItem(
    override val id: BlockId,
    override val children: List<Block>,
    val checked: Boolean = false,
) : ContainerBlock
