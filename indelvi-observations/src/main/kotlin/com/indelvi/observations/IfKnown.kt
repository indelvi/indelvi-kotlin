package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * A [Measure] or an [Observation], or nothing if this version of the library does not know its type.
 *
 * A service can send types that are newer than an app. Read a list of these, so that one of them does not stop the app
 * from reading the others. Anything else that is wrong with an item is still an error.
 *
 * @property value The measure or observation, or `null` if its type is unknown.
 */
@Serializable(with = IfKnownSerializer::class)
public data class IfKnown<out T : Any>(
    public val value: T?,
)

/**
 * Reads and writes an [IfKnown]. It supports only JSON.
 *
 * It throws `SerializationException` if you write one without a value, because the original JSON is not kept.
 *
 * @param valueSerializer [MeasureSerializer] or [ObservationSerializer]. The constructor throws `IllegalArgumentException`
 * for another one.
 */
public class IfKnownSerializer<T : Any>(
    private val valueSerializer: KSerializer<T>,
) : KSerializer<IfKnown<T>> {
    init {
        // In a list, an unknown type would hide the items after it.
        require(valueSerializer === MeasureSerializer || valueSerializer === ObservationSerializer) {
            "IfKnown can hold only a measure or an observation."
        }
    }

    override val descriptor: SerialDescriptor =
        SerialDescriptor("com.indelvi.observations.IfKnown", valueSerializer.descriptor)

    override fun deserialize(decoder: Decoder): IfKnown<T> =
        try {
            IfKnown(decoder.decodeSerializableValue(valueSerializer))
        } catch (_: UnknownTypeException) {
            IfKnown(null)
        }

    override fun serialize(
        encoder: Encoder,
        value: IfKnown<T>,
    ) {
        val known = value.value ?: throw SerializationException("Cannot write an item of an unknown type.")
        encoder.encodeSerializableValue(valueSerializer, known)
    }
}

/** Says that nothing is wrong but the type. The decoder has then read the whole item, so it can go on to the next. */
internal class UnknownTypeException(
    property: String,
) : SerializationException("\"$property\": this version of the library does not know the type.")
