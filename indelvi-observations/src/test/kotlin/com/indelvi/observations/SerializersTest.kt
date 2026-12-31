package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SerializersTest {
    @Test
    fun `the types work as properties and as keys of another class`() {
        val json =
            """{"levels":{"100000000001":"interval"},"types":{"behavior_frequency":9007199254740991},""" +
                """"ratings":{"50":10}}"""

        val entry = Json.decodeFromString<Entry>(json)

        assertEquals(mapOf(MeasureId(100_000_000_001) to MeasurementLevel.INTERVAL), entry.levels)
        assertEquals(mapOf(MeasureType.BEHAVIOR_FREQUENCY to ObservationId(9_007_199_254_740_991)), entry.types)
        assertEquals(mapOf(SpeechClarity.DEVELOPING to Completeness.PARTIAL), entry.ratings)
        assertEquals(json, Json.encodeToString(entry))
    }

    @Test
    fun `an error never quotes the JSON`() {
        val values =
            listOf(
                "-7",
                "\"Secret\"",
                "1.5",
                "99999999999999999999",
                "true",
                "null",
                "[10]",
                "{\"a\":10}",
                "{\"d\":",
                "{",
                "",
            )
        for (serializer in serializers) {
            for (value in values) {
                val json = """{"name":"private","value":$value}"""

                val error =
                    assertFailsWith<SerializationException>("$serializer $value") {
                        Json.decodeFromString(Private.serializer(serializer), json)
                    }

                val text = generateSequence<Throwable>(error) { it.cause }.joinToString()
                assertTrue("private" !in text && "Secret" !in text && "99999" !in text, text)
            }
        }
    }

    private val serializers: List<KSerializer<out Any>> =
        listOf(
            BehaviorFrequency.serializer(),
            SpeechClarity.serializer(),
            Completeness.serializer(),
            MeasureId.serializer(),
            WordId.serializer(),
            SentenceId.serializer(),
            ChecklistItemId.serializer(),
            SpeechSound.serializer(),
            ObservationId.serializer(),
            MeasureType.serializer(),
            MeasurementLevel.serializer(),
            Measure.serializer(),
            Observation.serializer(),
        )

    @Serializable
    private class Private<T>(
        val name: String,
        val value: T,
    )

    @Serializable
    private class Entry(
        val levels: Map<MeasureId, MeasurementLevel>,
        val types: Map<MeasureType, ObservationId>,
        val ratings: Map<SpeechClarity, Completeness>,
    )
}
