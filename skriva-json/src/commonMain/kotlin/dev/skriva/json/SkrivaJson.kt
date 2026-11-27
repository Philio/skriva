package dev.skriva.json

import dev.skriva.core.Document
import kotlinx.serialization.json.Json

object SkrivaJson {

    fun write(document: Document): String = Json.encodeToString(DocumentSerializer, document)

    fun read(json: String): Document = Json.decodeFromString(DocumentSerializer, json)
}
