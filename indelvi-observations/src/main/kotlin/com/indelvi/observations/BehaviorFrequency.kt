package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * How often a person shows a behavior, from the lowest rating to the highest.
 *
 * @property code The number for the rating in JSON and in storage.
 */
@Serializable(with = BehaviorFrequencySerializer::class)
public enum class BehaviorFrequency(
    public val code: Int,
) {
    /** The behavior is not observed. */
    NEVER(0),

    /** The behavior is observed for the first time. */
    EMERGING(10),

    /** The behavior is observed sometimes. */
    DEVELOPING(50),

    /** The behavior is observed often or usually. */
    ACHIEVED(90),
    ;

    public companion object {
        /** Gets the rating with a code, or `null` if no rating has it. An unknown rating is not the same as [NEVER]. */
        public fun fromCode(code: Int): BehaviorFrequency? = entries.firstOrNull { it.code == code }
    }
}

/** Reads and writes a rating as its code, and refuses anything else. The error never quotes the input. */
public object BehaviorFrequencySerializer : KSerializer<BehaviorFrequency> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("com.indelvi.observations.BehaviorFrequency", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): BehaviorFrequency {
        val code =
            try {
                decoder.decodeInt()
            } catch (_: IllegalArgumentException) {
                // That exception quotes the JSON around the rating, so it is not the cause of the one below.
                null
            }
        return code?.let(BehaviorFrequency::fromCode)
            ?: throw SerializationException("Expected the code of a behavior frequency.")
    }

    override fun serialize(
        encoder: Encoder,
        value: BehaviorFrequency,
    ) {
        encoder.encodeInt(value.code)
    }
}
