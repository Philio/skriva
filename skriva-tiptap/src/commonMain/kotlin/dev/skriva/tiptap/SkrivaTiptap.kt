package dev.skriva.tiptap

import dev.skriva.core.Document
import kotlinx.serialization.json.Json

object SkrivaTiptap {

    fun write(document: Document): String = Json.encodeToString(TiptapDocumentSerializer, document)

    fun read(json: String): Document = Json.decodeFromString(TiptapDocumentSerializer, json)
}
