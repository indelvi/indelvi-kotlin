package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/**
 * How much of something a person completes, from the lowest rating to the highest.
 *
 * @property code The number for the rating in JSON and in storage.
 */
@Serializable(with = CompletenessSerializer::class)
public enum class Completeness(
    public val code: Int,
) : ObservationValue {
    /** Part of it is complete. */
    PARTIAL(10),

    /** It is becoming complete. */
    DEVELOPING(50),

    /** All of it is complete. */
    COMPLETE(90),
    ;

    public companion object {
        /** Gets the rating with a code, or `null` if no rating has it. */
        public fun fromCode(code: Int): Completeness? = entries.firstOrNull { it.code == code }
    }
}

/** Reads and writes a [Completeness] as its code. */
public object CompletenessSerializer : KSerializer<Completeness> by completenessCodes

internal val completenessCodes =
    NumberSerializer(
        "Completeness",
        "the code of a completeness",
        { number -> Completeness.entries.firstOrNull { it.code.toLong() == number } },
        { it.code.toLong() },
    )
