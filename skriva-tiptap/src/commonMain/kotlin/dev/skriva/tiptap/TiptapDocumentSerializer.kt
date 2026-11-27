package dev.skriva.tiptap

import dev.skriva.core.Document
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object TiptapDocumentSerializer : KSerializer<Document> {
    private val node = TiptapNode.serializer()

    @OptIn(ExperimentalSerializationApi::class)
    override val descriptor: SerialDescriptor = SerialDescriptor("dev.skriva.tiptap.Document", node.descriptor)

    override fun serialize(encoder: Encoder, value: Document) = encoder.encodeSerializableValue(node, value.toTiptap())

    override fun deserialize(decoder: Decoder): Document = TiptapReader().read(decoder.decodeSerializableValue(node))
}
