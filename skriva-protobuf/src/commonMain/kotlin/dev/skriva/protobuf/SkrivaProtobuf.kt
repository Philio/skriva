@file:OptIn(ExperimentalSerializationApi::class)

package dev.skriva.protobuf

import dev.skriva.core.Document
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf

object SkrivaProtobuf {

    fun write(document: Document): ByteArray = ProtoBuf.encodeToByteArray(ProtobufDocumentSerializer, document)

    fun read(bytes: ByteArray): Document = ProtoBuf.decodeFromByteArray(ProtobufDocumentSerializer, bytes)
}
