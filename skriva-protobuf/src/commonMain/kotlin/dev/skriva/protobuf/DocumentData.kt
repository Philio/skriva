@file:OptIn(ExperimentalSerializationApi::class)

package dev.skriva.protobuf

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
@SerialName("dev.skriva.protobuf.Document")
internal class DocumentData(@ProtoNumber(1) @EncodeDefault(NEVER) val blocks: List<BlockData> = emptyList())

@Serializable
internal class BlockData(
    @ProtoNumber(1) @EncodeDefault(NEVER) val kind: Int = BlockKind.Paragraph,
    @ProtoNumber(2) @EncodeDefault(NEVER) val text: String = "",
    @ProtoNumber(3) @EncodeDefault(NEVER) val marks: List<MarkData> = emptyList(),
    @ProtoNumber(4) @EncodeDefault(NEVER) val blocks: List<BlockData> = emptyList(),
    @ProtoNumber(5) @EncodeDefault(NEVER) val level: Int? = null,
    @ProtoNumber(6) @EncodeDefault(NEVER) val align: Int = Align.None,
    @ProtoNumber(7) @EncodeDefault(NEVER) val style: String? = null,
    @ProtoNumber(8) @EncodeDefault(NEVER) val language: String? = null,
    @ProtoNumber(9) @EncodeDefault(NEVER) val start: Int? = null,
    @ProtoNumber(10) @EncodeDefault(NEVER) val numbering: String? = null,
    @ProtoNumber(11) @EncodeDefault(NEVER) val checked: Boolean = false,
    @ProtoNumber(12) @EncodeDefault(NEVER) val type: String? = null,
    @ProtoNumber(13) @EncodeDefault(NEVER) val attrs: Map<String, String> = emptyMap(),
)

@Serializable
internal class MarkData(
    @ProtoNumber(1) @EncodeDefault(NEVER) val kind: Int = MarkKind.Bold,
    @ProtoNumber(2) @EncodeDefault(NEVER) val start: Int = 0,
    @ProtoNumber(3) @EncodeDefault(NEVER) val end: Int = 0,
    @ProtoNumber(4) @EncodeDefault(NEVER) val href: String? = null,
    @ProtoNumber(5) @EncodeDefault(NEVER) val target: StringValue? = null,
    @ProtoNumber(6) @EncodeDefault(NEVER) val rel: StringValue? = null,
    @ProtoNumber(7) @EncodeDefault(NEVER) val color: String? = null,
    @ProtoNumber(8) @EncodeDefault(NEVER) val backgroundColor: String? = null,
    @ProtoNumber(9) @EncodeDefault(NEVER) val font: String? = null,
)

@Serializable
internal class StringValue(@ProtoNumber(1) @EncodeDefault(NEVER) val value: String? = null)

internal object BlockKind {
    const val Paragraph = 0
    const val Heading = 1
    const val CodeBlock = 2
    const val HorizontalRule = 3
    const val Blockquote = 4
    const val BulletList = 5
    const val OrderedList = 6
    const val TaskList = 7
    const val ListItem = 8
    const val TaskItem = 9
    const val Custom = 10
}

internal object MarkKind {
    const val Bold = 0
    const val Italic = 1
    const val Underline = 2
    const val Strike = 3
    const val Code = 4
    const val Link = 5
    const val TextStyle = 6
}

internal object Align {
    const val None = 0
    const val Left = 1
    const val Center = 2
    const val Right = 3
    const val Justify = 4
}
