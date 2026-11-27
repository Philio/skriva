@file:OptIn(ExperimentalSerializationApi::class)

package dev.skriva.json

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

@Serializable
@JsonIgnoreUnknownKeys
internal class DocumentData(val blocks: List<BlockData> = emptyList())

@Serializable
@JsonIgnoreUnknownKeys
internal class BlockData(
    val type: String,
    @EncodeDefault(NEVER) val level: Int? = null,
    @EncodeDefault(NEVER) val text: String = "",
    @EncodeDefault(NEVER) val marks: List<MarkData> = emptyList(),
    @EncodeDefault(NEVER) val align: String? = null,
    @EncodeDefault(NEVER) val style: String? = null,
    @EncodeDefault(NEVER) val language: String? = null,
    @EncodeDefault(NEVER) val start: Int? = null,
    @EncodeDefault(NEVER) val numbering: String? = null,
    @EncodeDefault(NEVER) val checked: Boolean = false,
    @EncodeDefault(NEVER) val attrs: Map<String, String> = emptyMap(),
    @EncodeDefault(NEVER) val blocks: List<BlockData> = emptyList(),
)

@Serializable
@JsonIgnoreUnknownKeys
internal class MarkData(
    val type: String,
    val start: Int,
    val end: Int,
    @EncodeDefault(NEVER) val href: String? = null,
    @EncodeDefault(NEVER) val target: String? = DefaultTarget,
    @EncodeDefault(NEVER) val rel: String? = DefaultRel,
    @EncodeDefault(NEVER) val color: String? = null,
    @EncodeDefault(NEVER) val backgroundColor: String? = null,
    @EncodeDefault(NEVER) val font: String? = null,
)

internal const val DefaultTarget = "_blank"
internal const val DefaultRel = "noopener noreferrer nofollow"
