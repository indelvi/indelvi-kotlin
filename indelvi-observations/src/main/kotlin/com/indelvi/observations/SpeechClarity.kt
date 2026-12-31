package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/**
 * How clearly a person says something, from the lowest rating to the highest.
 *
 * @property code The number for the rating in JSON and in storage.
 */
@Serializable(with = SpeechClaritySerializer::class)
public enum class SpeechClarity(
    public val code: Int,
) : ObservationValue {
    /** People who know the speaker sometimes recognize it. Other people usually do not. */
    UNCLEAR(10),

    /** People who know the speaker mostly understand it. Other people only recognize it at times. */
    DEVELOPING(50),

    /** Most people understand it, whether they know the speaker or not. */
    CLEAR(90),
    ;

    public companion object {
        /** Gets the rating with a code, or `null` if no rating has it. */
        public fun fromCode(code: Int): SpeechClarity? = entries.firstOrNull { it.code == code }
    }
}

/** Reads and writes a [SpeechClarity] as its code. */
public object SpeechClaritySerializer : KSerializer<SpeechClarity> by speechClarityCodes

internal val speechClarityCodes =
    NumberSerializer(
        "SpeechClarity",
        "the code of a speech clarity",
        { number -> SpeechClarity.entries.firstOrNull { it.code.toLong() == number } },
        { it.code.toLong() },
    )
