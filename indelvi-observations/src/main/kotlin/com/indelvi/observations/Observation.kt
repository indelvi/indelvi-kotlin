package com.indelvi.observations

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Objects

/**
 * What someone observed, and when.
 *
 * Use [create] for a new observation. The constructor is for one that you stored. It throws `IllegalArgumentException` if a
 * time is not possible, or if a [Count] or an [Amount] has a parameter.
 *
 * @property id Tells the observation from the others that have the same source. To send an observation again, keep its ID.
 * @property measureId The measure that the observation answers.
 * @property value What someone observed.
 * @param time When someone observed it. It cannot be before the year 2000, or more than a minute after [recorded].
 * @param recorded When someone recorded it, or `null` if that was at the same time.
 * @property parameter The word, sentence, speech sound or checklist item that the observation is about, or `null` if the
 * measure is not about one of those.
 */
@Serializable(with = ObservationSerializer::class)
public class Observation(
    public val id: ObservationId,
    public val measureId: MeasureId,
    public val value: ObservationValue,
    time: Instant,
    recorded: Instant? = null,
    public val parameter: ObservationParameter? = null,
) {
    /** When someone observed it, to the millisecond. */
    public val time: Instant = time.truncatedTo(ChronoUnit.MILLIS)

    /** When someone recorded it, to the millisecond, or `null` if that was at the same time. */
    public val recorded: Instant? = recorded?.truncatedTo(ChronoUnit.MILLIS)

    internal val type: MeasureType =
        requireNotNull(
            MeasureType.entries.firstOrNull { it.valueType == value.type && it.parameterType == parameter?.type },
        ) { "A count or an amount cannot have a parameter." }

    init {
        require(this.time >= FIRST_TIME) { "The time of an observation cannot be before the year 2000." }
        require(this.time <= LAST_TIME && (this.recorded ?: this.time) <= LAST_TIME) {
            "A time cannot be after the year 9999."
        }
        require(this.recorded == null || Duration.between(this.recorded, this.time) <= TOLERANCE) {
            "The time of an observation cannot be more than a minute after the time of recording."
        }
    }

    override fun equals(other: Any?): Boolean =
        other is Observation &&
            id == other.id &&
            measureId == other.measureId &&
            value == other.value &&
            time == other.time &&
            recorded == other.recorded &&
            parameter == other.parameter

    override fun hashCode(): Int = Objects.hash(id, measureId, value, time, recorded, parameter)

    override fun toString(): String =
        "Observation(id=$id, measureId=$measureId, value=$value, time=$time, recorded=$recorded, parameter=$parameter)"

    public companion object {
        private val FIRST_TIME = Instant.parse("2000-01-01T00:00:00Z")
        private val LAST_TIME = Instant.parse("9999-12-31T23:59:59.999Z")

        // Two clocks can differ, so an observation can seem to come a little after its recording.
        private val TOLERANCE = Duration.ofMinutes(1)

        /**
         * Records an answer to the question of a measure, with a random ID.
         *
         * @param parameter The word, sentence, speech sound or checklist item, if the measure is about one of those.
         * @param time When someone observed it, if that was earlier. The observation then has [now] as its time of recording.
         * @param now The current time.
         * @throws IllegalArgumentException if the measure takes another type of value or parameter, or if a time is not
         * possible.
         */
        public fun create(
            measure: Measure,
            value: ObservationValue,
            parameter: ObservationParameter? = null,
            time: Instant? = null,
            now: Instant = Instant.now(),
        ): Observation {
            require(value.type == measure.type.valueType) { "The measure takes another type of value." }
            val parameterType = measure.type.parameterType
            require(parameter?.type == parameterType) {
                "The parameter for this measure must be ${parameterType?.description ?: "null"}."
            }
            val recorded = if (time == null) null else now
            return Observation(ObservationId.random(), measure.id, value, time ?: now, recorded, parameter)
        }
    }
}

/** Reads and writes an [Observation] as the JSON object that Indelvi's services use. It supports only JSON. */
public object ObservationSerializer : KSerializer<Observation> by observations

private val observations =
    ObjectSerializer(
        "Observation",
        "d",
        { type -> listOf("i", "t", "r", "m", "v") + if (type.parameterType == null) emptyList() else listOf("p") },
        ::readObservation,
        ::writeObservation,
    )

private fun readObservation(
    type: MeasureType,
    json: JsonObject,
) = Observation(
    id = observationIds.read(json, "i"),
    measureId = measureIds.read(json, "m"),
    value = readValue(json, type.valueType),
    time = json.read("t", TIME) { it.time() },
    recorded = json.readOrNull("r", TIME) { it.time() },
    parameter = type.parameterType?.let { readParameter(json, it) },
)

private const val TIME = "a time in milliseconds"

private fun JsonElement.time(): Instant? = wholeNumber()?.let(Instant::ofEpochMilli)

private fun readValue(
    json: JsonObject,
    type: ValueType,
): ObservationValue =
    when (type) {
        ValueType.BINARY -> {
            json.read("v", "\"0\" or \"1\"") { element ->
                when (element.text()) {
                    "0" -> Binary(false)
                    "1" -> Binary(true)
                    else -> null
                }
            }
        }

        ValueType.COUNT -> {
            json.read("v", "a count") { element -> element.wholeNumber()?.takeIf { it in Count.VALUES }?.let(::Count) }
        }

        ValueType.AMOUNT -> {
            json.read("v", "an amount") { element -> element.decimal()?.let(::Amount) }
        }

        ValueType.BEHAVIOR_FREQUENCY -> {
            behaviorFrequencyCodes.read(json, "v")
        }

        ValueType.SPEECH_CLARITY -> {
            speechClarityCodes.read(json, "v")
        }

        ValueType.COMPLETENESS -> {
            completenessCodes.read(json, "v")
        }
    }

private fun readParameter(
    json: JsonObject,
    type: ParameterType,
): ObservationParameter =
    when (type) {
        ParameterType.SPEECH_SOUND -> speechSounds.read(json, "p")
        ParameterType.WORD -> wordIds.read(json, "p")
        ParameterType.SENTENCE -> sentenceIds.read(json, "p")
        ParameterType.CHECKLIST_ITEM -> checklistItemIds.read(json, "p")
    }

private val decimal = Regex("-?(0|[1-9][0-9]*)([.][0-9]+)?([eE][+-]?[0-9]+)?")

private fun JsonElement.decimal(): BigDecimal? =
    (this as? JsonPrimitive)?.takeIf { !it.isString && decimal.matches(it.content) }?.content?.toBigDecimalOrNull()

private fun writeObservation(observation: Observation) =
    buildJsonObject {
        put("d", observation.type.code)
        put("i", observation.id.value)
        put("t", observation.time.toEpochMilli())
        observation.recorded?.let { put("r", it.toEpochMilli()) }
        put("m", observation.measureId.value)
        observation.parameter?.let { put("p", writeParameter(it)) }
        put("v", writeValue(observation.value))
    }

private fun writeParameter(parameter: ObservationParameter): JsonPrimitive =
    when (parameter) {
        is SpeechSound -> JsonPrimitive(parameter.text)
        is WordId -> JsonPrimitive(parameter.value)
        is SentenceId -> JsonPrimitive(parameter.value)
        is ChecklistItemId -> JsonPrimitive(parameter.value)
    }

@OptIn(ExperimentalSerializationApi::class)
private fun writeValue(value: ObservationValue): JsonPrimitive =
    when (value) {
        is Binary -> JsonPrimitive(if (value.value) "1" else "0")

        is Count -> JsonPrimitive(value.value)

        // `JsonPrimitive` would write it as a `Double`, which has fewer digits.
        is Amount -> JsonUnquotedLiteral(value.toString())

        is BehaviorFrequency -> JsonPrimitive(value.code)

        is SpeechClarity -> JsonPrimitive(value.code)

        is Completeness -> JsonPrimitive(value.code)
    }
