package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import java.io.File
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Checks that this library reads and writes what .NET does, with data that indelvi-dotnet checks too. */
class SharedCasesTest {
    private val observations = read("observations.json")
    private val measures = read("measures.json")

    private fun read(file: String): List<JsonObject> {
        val json = Json.parseToJsonElement(file(file))
        return json.jsonObject
            .getValue("cases")
            .jsonArray
            .map { it.jsonObject }
    }

    private fun file(name: String) = File("../test-data/indelvi-dotnet/$name").readText()

    private fun JsonObject.text(property: String) = getValue(property).jsonPrimitive.content

    private val JsonObject.reads get() = get("reads")?.jsonObject

    /** The name of a constant in .NET, such as BehaviorFrequency for BEHAVIOR_FREQUENCY. */
    private val Enum<*>.dotNetName
        get() = name.split('_').joinToString("") { word -> word.lowercase().replaceFirstChar { it.uppercase() } }

    @Test
    fun `the library has every type`() {
        for (cases in listOf(observations, measures)) {
            assertEquals(
                MeasureType.entries.map { it.dotNetName }.toSet(),
                cases.mapNotNull { it.reads?.text("type") }.toSet(),
            )
        }
    }

    @TestFactory
    fun observations() =
        cases(observations, Observation.serializer()) { expected, observation ->
            assertEquals(expected.text("type"), observation.type.dotNetName)
            assertEquals(expected.text("id"), observation.id.toString())
            assertEquals(Instant.parse(expected.text("time")), observation.time)
            assertEquals(expected["recorded"]?.let { Instant.parse(it.jsonPrimitive.content) }, observation.recorded)
            assertEquals(expected.text("measure"), observation.measureId.toString())
            assertEquals(expected["parameter"]?.jsonPrimitive?.content, observation.parameter?.toString())
            val value = expected.getValue("value").jsonPrimitive
            when (val actual = observation.value) {
                is Binary -> assertEquals(value.boolean, actual.value)
                is Count -> assertEquals(value.long, actual.value)
                is Amount -> assertEquals(value.double, actual.value.toDouble())
                is BehaviorFrequency -> assertEquals(value.content, actual.dotNetName)
                is SpeechClarity -> assertEquals(value.content, actual.dotNetName)
                is Completeness -> assertEquals(value.content, actual.dotNetName)
            }
        }

    @TestFactory
    fun measures() =
        cases(measures, Measure.serializer()) { expected, measure ->
            assertEquals(expected.text("type"), measure.type.dotNetName)
            assertEquals(expected.text("id"), measure.id.toString())
            assertEquals(expected.text("uri"), measure.uri)
            assertEquals(expected.text("level"), measure.level.name.lowercase())
            assertEquals(expected.text("name"), measure.name)
            assertEquals(expected.text("statement"), measure.statement)
            assertEquals(expected.text("sequence"), measure.sequence.toString())
            assertEquals(expected.getValue("unit").jsonPrimitive.contentOrNull, measure.unit)
            assertEquals(expected.getValue("extensive").jsonPrimitive.boolean, measure.isExtensive)
        }

    private fun <T> cases(
        cases: List<JsonObject>,
        serializer: KSerializer<T>,
        check: (JsonObject, T) -> Unit,
    ): List<DynamicTest> =
        cases.map { case ->
            val json = case.text("json")
            val reads = case.reads
            dynamicTest(case.text("name")) {
                if (reads == null) {
                    checkRefuses(json, serializer)
                } else {
                    val value = Json.decodeFromString(serializer, json)
                    check(reads, value)
                    // .NET escapes more characters. Reading both removes that, and keeps the order and the digits.
                    val expected =
                        Json.parseToJsonElement(
                            (case["writes"] ?: case.getValue("json")).jsonPrimitive.content,
                        )
                    assertEquals(
                        expected.toString(),
                        Json.parseToJsonElement(Json.encodeToString(serializer, value)).toString(),
                    )
                }
            }
        }

    @TestFactory
    fun speechSounds() =
        read("speech-sound-readings.json").map { case ->
            dynamicTest(case.text("name")) {
                val sound = SpeechSound.fromText(case.text("text"))
                assertEquals(case["sound"]?.jsonPrimitive?.content, sound?.text)
                val json = Json.encodeToString(case.text("text"))
                if (sound == null) {
                    checkRefuses(json, SpeechSound.serializer())
                } else {
                    assertEquals(sound, Json.decodeFromString<SpeechSound>(json))
                    assertEquals("\"$sound\"", Json.encodeToString(sound))
                    assertEquals(sound, SpeechSound.fromText(sound.text))
                }
            }
        }

    @Test
    fun `has the same symbols and sounds`() {
        val list = Json.parseToJsonElement(file("speech-sounds.json")).jsonObject
        val expected = list.getValue("symbols").jsonArray.map { it.jsonObject.text("symbol") }

        val symbols = (Char.MIN_VALUE..Char.MAX_VALUE).map { "$it" }.filter { SpeechSound.fromText(it)?.text == it }

        assertEquals(expected.sorted(), symbols)
        val sounds = list.getValue("sounds").jsonArray.map { it.jsonObject.text("sound") }
        assertEquals(sounds, sounds.map { SpeechSound.fromText(it)?.text })
    }

    @Test
    fun `only an unknown type gives nothing in IfKnown`() {
        checkIfKnown(observations, IfKnownSerializer(Observation.serializer()))
        checkIfKnown(measures, IfKnownSerializer(Measure.serializer()))
    }

    private fun checkIfKnown(
        cases: List<JsonObject>,
        serializer: KSerializer<out IfKnown<*>>,
    ) {
        for (case in cases) {
            val result = runCatching { Json.decodeFromString(serializer, case.text("json")) }
            when {
                case.text("name") == "an unknown type" -> assertEquals(IfKnown(null), result.getOrThrow())
                case.reads != null -> assertTrue(result.getOrThrow().value != null, case.text("name"))
                else -> assertTrue(result.exceptionOrNull() is SerializationException, case.text("name"))
            }
        }
    }

    private fun checkRefuses(
        json: String,
        serializer: KSerializer<*>,
    ) {
        val error = assertFailsWith<SerializationException> { Json.decodeFromString(serializer, json) }

        assertNull(error.cause)
        val limits = setOf("1000000000000")
        for (number in Regex("[0-9]{3,}").findAll(json).map { it.value } - limits) {
            assertTrue(number !in error.message.orEmpty(), "The error has $number from the JSON: ${error.message}")
        }
    }
}
