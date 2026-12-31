package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * The type of value that the observations of a measure have, and the type of parameter if they have one.
 *
 * In the JSON of a measure or an observation, the type is a number. Anywhere else it is its name, such as
 * `behavior_frequency`.
 */
@Serializable(with = MeasureTypeSerializer::class)
public enum class MeasureType(
    internal val code: Int,
    internal val valueType: ValueType,
    internal val parameterType: ParameterType? = null,
) {
    /** A [Binary]. */
    BINARY(101, ValueType.BINARY),

    /** A [Binary] about a speech sound. */
    BINARY_SPEECH_SOUND(111, ValueType.BINARY, ParameterType.SPEECH_SOUND),

    /** A [Binary] about a word. */
    BINARY_WORD(112, ValueType.BINARY, ParameterType.WORD),

    /** A [Binary] about a sentence. */
    BINARY_SENTENCE(113, ValueType.BINARY, ParameterType.SENTENCE),

    /** A [Binary] about a checklist item. */
    BINARY_CHECKLIST_ITEM(114, ValueType.BINARY, ParameterType.CHECKLIST_ITEM),

    /** A [BehaviorFrequency]. */
    BEHAVIOR_FREQUENCY(1001, ValueType.BEHAVIOR_FREQUENCY),

    /** A [BehaviorFrequency] about a speech sound. */
    BEHAVIOR_FREQUENCY_SPEECH_SOUND(1011, ValueType.BEHAVIOR_FREQUENCY, ParameterType.SPEECH_SOUND),

    /** A [BehaviorFrequency] about a word. */
    BEHAVIOR_FREQUENCY_WORD(1012, ValueType.BEHAVIOR_FREQUENCY, ParameterType.WORD),

    /** A [BehaviorFrequency] about a sentence. */
    BEHAVIOR_FREQUENCY_SENTENCE(1013, ValueType.BEHAVIOR_FREQUENCY, ParameterType.SENTENCE),

    /** A [BehaviorFrequency] about a checklist item. */
    BEHAVIOR_FREQUENCY_CHECKLIST_ITEM(1014, ValueType.BEHAVIOR_FREQUENCY, ParameterType.CHECKLIST_ITEM),

    /** A [Count]. */
    COUNT(2001, ValueType.COUNT),

    /** An [Amount]. */
    AMOUNT(2010, ValueType.AMOUNT),

    /** A [SpeechClarity]. */
    SPEECH_CLARITY(3001, ValueType.SPEECH_CLARITY),

    /** A [SpeechClarity] about a speech sound. */
    SPEECH_CLARITY_SPEECH_SOUND(3011, ValueType.SPEECH_CLARITY, ParameterType.SPEECH_SOUND),

    /** A [SpeechClarity] about a word. */
    SPEECH_CLARITY_WORD(3012, ValueType.SPEECH_CLARITY, ParameterType.WORD),

    /** A [SpeechClarity] about a sentence. */
    SPEECH_CLARITY_SENTENCE(3013, ValueType.SPEECH_CLARITY, ParameterType.SENTENCE),

    /** A [SpeechClarity] about a checklist item. */
    SPEECH_CLARITY_CHECKLIST_ITEM(3014, ValueType.SPEECH_CLARITY, ParameterType.CHECKLIST_ITEM),

    /** A [Completeness]. */
    COMPLETENESS(4001, ValueType.COMPLETENESS),

    /** A [Completeness] about a speech sound. */
    COMPLETENESS_SPEECH_SOUND(4011, ValueType.COMPLETENESS, ParameterType.SPEECH_SOUND),

    /** A [Completeness] about a word. */
    COMPLETENESS_WORD(4012, ValueType.COMPLETENESS, ParameterType.WORD),

    /** A [Completeness] about a sentence. */
    COMPLETENESS_SENTENCE(4013, ValueType.COMPLETENESS, ParameterType.SENTENCE),

    /** A [Completeness] about a checklist item. */
    COMPLETENESS_CHECKLIST_ITEM(4014, ValueType.COMPLETENESS, ParameterType.CHECKLIST_ITEM),
}

/** Reads and writes a [MeasureType] as its name. */
public object MeasureTypeSerializer : KSerializer<MeasureType> by measureTypeNames

internal val measureTypeNames =
    TextSerializer(
        "MeasureType",
        "the name of a measure type",
        { text -> MeasureType.entries.firstOrNull { it.name.lowercase() == text } },
        { it.name.lowercase() },
    )

/** Reads the type of a measure or an observation, which is a number there. */
internal fun JsonObject.readType(property: String): MeasureType {
    val number = read(property, "the number of a measure type") { it.wholeNumber() }
    return MeasureType.entries.firstOrNull { it.code.toLong() == number } ?: throw UnknownTypeException(property)
}

/** The type of an [ObservationValue]. */
internal enum class ValueType(
    val strongestLevel: MeasurementLevel,
) {
    BINARY(MeasurementLevel.ORDINAL),
    BEHAVIOR_FREQUENCY(MeasurementLevel.ORDINAL),
    COUNT(MeasurementLevel.ABSOLUTE),
    AMOUNT(MeasurementLevel.RATIO),
    SPEECH_CLARITY(MeasurementLevel.ORDINAL),
    COMPLETENESS(MeasurementLevel.ORDINAL),
}

/** The type of an [ObservationParameter]. */
internal enum class ParameterType(
    val description: String,
) {
    SPEECH_SOUND("a speech sound"),
    WORD("the ID of a word"),
    SENTENCE("the ID of a sentence"),
    CHECKLIST_ITEM("the ID of a checklist item"),
}

internal val ObservationValue.type: ValueType
    get() =
        when (this) {
            is Binary -> ValueType.BINARY
            is BehaviorFrequency -> ValueType.BEHAVIOR_FREQUENCY
            is Count -> ValueType.COUNT
            is Amount -> ValueType.AMOUNT
            is SpeechClarity -> ValueType.SPEECH_CLARITY
            is Completeness -> ValueType.COMPLETENESS
        }

internal val ObservationParameter.type: ParameterType
    get() =
        when (this) {
            is SpeechSound -> ParameterType.SPEECH_SOUND
            is WordId -> ParameterType.WORD
            is SentenceId -> ParameterType.SENTENCE
            is ChecklistItemId -> ParameterType.CHECKLIST_ITEM
        }
