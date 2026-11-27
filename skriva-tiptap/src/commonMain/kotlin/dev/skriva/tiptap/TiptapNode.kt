@file:OptIn(ExperimentalSerializationApi::class)

package dev.skriva.tiptap

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys
import kotlinx.serialization.json.JsonObject

@Serializable
@JsonIgnoreUnknownKeys
internal class TiptapNode(
    val type: String,
    @EncodeDefault(NEVER) val attrs: JsonObject? = null,
    @EncodeDefault(NEVER) val content: List<TiptapNode>? = null,
    @EncodeDefault(NEVER) val marks: List<TiptapMark>? = null,
    @EncodeDefault(NEVER) val text: String? = null,
)

@Serializable
@JsonIgnoreUnknownKeys
internal class TiptapMark(
    val type: String,
    @EncodeDefault(NEVER) val attrs: JsonObject? = null,
)
