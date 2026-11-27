package dev.skriva.json

import dev.skriva.core.Document
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object DocumentSerializer : KSerializer<Document> {
    private val data = DocumentData.serializer()

    @OptIn(ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor = SerialDescriptor("dev.skriva.core.Document", data.descriptor)

    override fun serialize(encoder: Encoder, value: Document) = encoder.encodeSerializableValue(data, value.toData())

    override fun deserialize(decoder: Decoder): Document = DocumentReader().read(decoder.decodeSerializableValue(data))
}
