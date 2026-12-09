package com.alvarogg.bip.core.network.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Reads a JSON string or number as a [String]. EMT's docs and examples disagree on the type of
 * some identifiers (e.g. `"line": "45"` or `45`), so those fields accept both.
 */
internal object EmtLenientStringSerializer : KSerializer<String> {

    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.alvarogg.bip.core.network.EmtLenientString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val jsonDecoder = decoder as? JsonDecoder ?: return decoder.decodeString()
        val element = jsonDecoder.decodeJsonElement()
        if (element is JsonPrimitive && element !is JsonNull) return element.content
        throw SerializationException("Expected a string or a number but found $element")
    }

    override fun serialize(encoder: Encoder, value: String) = encoder.encodeString(value)
}
