package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * The type of value that the observations of a measure have.
 *
 * In the JSON of a measure or an observation, the type is a number. Anywhere else it is its name, such as
 * `behavior_frequency`.
 */
@Serializable(with = MeasureTypeSerializer::class)
public enum class MeasureType(
    internal val code: Int,
    internal val strongestLevel: MeasurementLevel,
) {
    /** A [Binary]. */
    BINARY(101, MeasurementLevel.ORDINAL),

    /** A [BehaviorFrequency]. */
    BEHAVIOR_FREQUENCY(1001, MeasurementLevel.ORDINAL),

    /** A [Count]. */
    COUNT(2001, MeasurementLevel.ABSOLUTE),

    /** An [Amount]. */
    AMOUNT(2010, MeasurementLevel.RATIO),

    /** A [SpeechClarity]. */
    SPEECH_CLARITY(3001, MeasurementLevel.ORDINAL),

    /** A [Completeness]. */
    COMPLETENESS(4001, MeasurementLevel.ORDINAL),
}

/** Reads and writes a [MeasureType] as its name. */
public object MeasureTypeSerializer : KSerializer<MeasureType> by measureTypeNames

internal val measureTypeNames =
    NameSerializer(
        "MeasureType",
        "the name of a measure type",
        MeasureType.entries,
    )

/** Reads the type of a measure or an observation, which is a number there. */
internal fun JsonObject.readType(property: String): MeasureType {
    val number = read(property, "the number of a measure type") { it.wholeNumber() }
    return MeasureType.entries.firstOrNull { it.code.toLong() == number } ?: throw UnknownTypeException(property)
}

internal val ObservationValue.type: MeasureType
    get() =
        when (this) {
            is Binary -> MeasureType.BINARY
            is BehaviorFrequency -> MeasureType.BEHAVIOR_FREQUENCY
            is Count -> MeasureType.COUNT
            is Amount -> MeasureType.AMOUNT
            is SpeechClarity -> MeasureType.SPEECH_CLARITY
            is Completeness -> MeasureType.COMPLETENESS
        }
