package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// The exceptions of kotlinx.serialization quote the JSON around a problem, which can be personal. The code here replaces
// them, and does not keep them as a cause.

/** Reads and writes a value as a whole number. */
internal class NumberSerializer<T : Any>(
    name: String,
    private val expected: String,
    private val fromNumber: (Long) -> T?,
    private val toNumber: (T) -> Long,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("$PACKAGE.$name", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): T {
        val number = decoder.decodeOrNull { decodeLong() }
        return number?.let(fromNumber) ?: throw SerializationException("Expected $expected.")
    }

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) {
        encoder.encodeLong(toNumber(value))
    }

    /** Reads a property of an observation or a measure. Unlike [deserialize], it refuses a number in quotes. */
    fun read(
        json: JsonObject,
        property: String,
    ): T = json.read(property, expected) { it.wholeNumber()?.let(fromNumber) }
}

/** Reads and writes a constant as its name in lowercase. */
internal class NameSerializer<T : Enum<T>>(
    name: String,
    private val expected: String,
    private val entries: List<T>,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("$PACKAGE.$name", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): T {
        val name = decoder.decodeOrNull { decodeString() }
        return entries.firstOrNull { it.name.lowercase() == name }
            ?: throw SerializationException("Expected $expected.")
    }

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) {
        encoder.encodeString(value.name.lowercase())
    }
}

/** Reads and writes a JSON object with [properties], of which the first is its type. It ignores other properties. */
internal class ObjectSerializer<T>(
    name: String,
    private val properties: List<String>,
    private val read: (JsonObject) -> T,
    private val write: (T) -> JsonObject,
) : KSerializer<T> {
    override val descriptor: SerialDescriptor = SerialDescriptor("$PACKAGE.$name", MAP)

    override fun deserialize(decoder: Decoder): T {
        require(decoder is JsonDecoder) { "Only JSON is supported." }
        val found =
            decoder.decodeOrNull { decodeProperties() } ?: throw SerializationException("Expected a JSON object.")
        // .NET refuses both of these. `JsonObject` would hide them.
        val type = properties.first()
        if (found.firstOrNull()?.first != type) {
            throw SerializationException("\"$type\" must be the first property.")
        }
        for (name in properties) {
            if (found.count { it.first == name } > 1) throw SerializationException("\"$name\" occurs twice.")
        }
        return try {
            read(JsonObject(found.toMap()))
        } catch (e: SerializationException) {
            throw e
        } catch (e: IllegalArgumentException) {
            throw SerializationException(e.message)
        }
    }

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) {
        require(encoder is JsonEncoder) { "Only JSON is supported." }
        encoder.encodeJsonElement(write(value))
    }

    private fun Decoder.decodeProperties(): List<Pair<String, JsonElement>> =
        decodeStructure(MAP) {
            buildList {
                while (true) {
                    val index = decodeElementIndex(MAP)
                    if (index == CompositeDecoder.DECODE_DONE) break
                    val name = decodeStringElement(MAP, index)
                    val valueIndex = decodeElementIndex(MAP)
                    add(name to decodeSerializableElement(MAP, valueIndex, JsonElement.serializer()))
                }
            }
        }

    private companion object {
        val MAP = MapSerializer(String.serializer(), JsonElement.serializer()).descriptor
    }
}

private const val PACKAGE = "com.indelvi.observations"

private fun <T : Any> Decoder.decodeOrNull(decode: Decoder.() -> T): T? =
    try {
        decode()
    } catch (_: IllegalArgumentException) {
        null
    }

/** Reads a property that must be there. */
internal fun <T : Any> JsonObject.read(
    property: String,
    expected: String,
    read: (JsonElement) -> T?,
): T = this[property]?.let(read) ?: throw SerializationException("\"$property\": expected $expected.")

/** Reads a property that can be missing or `null`. */
internal fun <T : Any> JsonObject.readOrNull(
    property: String,
    expected: String,
    read: (JsonElement) -> T?,
): T? = if (this[property].let { it == null || it is JsonNull }) null else read(property, expected, read)

/** The number, or `null` for anything else. As in .NET, that includes `1.0` and `-0`. */
internal fun JsonElement.wholeNumber(): Long? {
    val text = (this as? JsonPrimitive)?.takeUnless { it.isString }?.content
    return text?.toLongOrNull()?.takeIf { it.toString() == text }
}

/** `true` or `false`, or `null` for anything else. Unlike `booleanOrNull`, that includes `TRUE`. */
internal fun JsonElement.trueOrFalse(): Boolean? =
    (this as? JsonPrimitive)?.takeUnless { it.isString }?.content?.toBooleanStrictOrNull()

/** The text, or `null` for anything else. */
internal fun JsonElement.text(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
