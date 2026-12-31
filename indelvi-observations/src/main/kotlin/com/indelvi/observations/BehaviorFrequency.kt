package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/**
 * How often a person shows a behavior, from the lowest rating to the highest.
 *
 * @property code The number for the rating in JSON and in storage.
 */
@Serializable(with = BehaviorFrequencySerializer::class)
public enum class BehaviorFrequency(
    public val code: Int,
) : ObservationValue {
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

/** Reads and writes a [BehaviorFrequency] as its code. */
public object BehaviorFrequencySerializer : KSerializer<BehaviorFrequency> by behaviorFrequencyCodes

internal val behaviorFrequencyCodes =
    NumberSerializer(
        "BehaviorFrequency",
        "the code of a behavior frequency",
        { number -> BehaviorFrequency.entries.firstOrNull { it.code.toLong() == number } },
        { it.code.toLong() },
    )
