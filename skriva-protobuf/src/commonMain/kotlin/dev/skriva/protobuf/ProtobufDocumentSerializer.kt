package dev.skriva.protobuf

import dev.skriva.core.Document
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object ProtobufDocumentSerializer : KSerializer<Document> {
    private val data = DocumentData.serializer()

    override val descriptor: SerialDescriptor = data.descriptor

    override fun serialize(encoder: Encoder, value: Document) = encoder.encodeSerializableValue(data, value.toData())

    override fun deserialize(decoder: Decoder): Document = DocumentReader().read(decoder.decodeSerializableValue(data))
}
