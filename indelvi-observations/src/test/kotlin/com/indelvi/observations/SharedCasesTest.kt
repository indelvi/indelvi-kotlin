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

    /** These are about an item such as a word. The library does not have them yet. */
    private val missingTypes =
        listOf("Binary", "BehaviorFrequency", "SpeechClarity", "Completeness")
            .flatMap { value -> listOf("SpeechSound", "Word", "Sentence", "ChecklistItem").map { "$value$it" } }
            .toSet()

    private fun read(file: String): List<JsonObject> {
        val json = Json.parseToJsonElement(File("../test-data/indelvi-dotnet/$file").readText())
        return json.jsonObject
            .getValue("cases")
            .jsonArray
            .map { it.jsonObject }
    }

    private fun JsonObject.text(property: String) = getValue(property).jsonPrimitive.content

    private val JsonObject.reads get() = get("reads")?.jsonObject

    /** The name of a constant in .NET, such as BehaviorFrequency for BEHAVIOR_FREQUENCY. */
    private val Enum<*>.dotNetName
        get() = name.split('_').joinToString("") { word -> word.lowercase().replaceFirstChar { it.uppercase() } }

    @Test
    fun `the library has every type but the missing ones`() {
        val types = MeasureType.entries.map { it.dotNetName } + missingTypes
        for (cases in listOf(observations, measures)) {
            assertEquals(types.toSet(), cases.mapNotNull { it.reads?.text("type") }.toSet())
        }
        val codes = observations.filter { it.reads != null }.associate { it.reads!!.text("type") to it.text("json") }
        for (type in MeasureType.entries) {
            val json = Json.parseToJsonElement(codes.getValue(type.dotNetName)).jsonObject
            assertEquals(type.code.toString(), json.text("d"))
        }
    }

    @TestFactory
    fun observations() =
        cases(observations, Observation.serializer()) { expected, observation ->
            assertEquals(expected.text("type"), observation.value.type.dotNetName)
            assertEquals(expected.text("id"), observation.id.toString())
            assertEquals(Instant.parse(expected.text("time")), observation.time)
            assertEquals(expected["recorded"]?.let { Instant.parse(it.jsonPrimitive.content) }, observation.recorded)
            assertEquals(expected.text("measure"), observation.measureId.toString())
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
                if (reads == null || reads.text("type") in missingTypes) {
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

    /**
     * Many cases that a reader must refuse are about a word, but have a problem that is not in the word. The library
     * would refuse all of those for their type, so this gives them a type that it has.
     */
    @TestFactory
    fun `refused observations without their word`(): List<DynamicTest> {
        val cases =
            observations.filter {
                it.reads == null && "\"d\":112" in it.text("json") && "word" !in it.text("name").lowercase()
            }
        assertTrue(cases.size > 20)
        return cases.map { case ->
            dynamicTest(case.text("name")) {
                val json = case.text("json").replace("\"d\":112", "\"d\":101").replace("\"p\":819665079228,", "")
                val hadRepeatedWord = case.text("name") == "the parameter twice"
                if (hadRepeatedWord) {
                    Json.decodeFromString<Observation>(
                        json,
                    )
                } else {
                    checkRefuses(json, Observation.serializer())
                }
            }
        }
    }

    @Test
    fun `only a type that is unknown or missing gives nothing in IfKnown`() {
        checkIfKnown(observations, "d", IfKnownSerializer(Observation.serializer()))
        checkIfKnown(measures, "type", IfKnownSerializer(Measure.serializer()))
    }

    private fun checkIfKnown(
        cases: List<JsonObject>,
        type: String,
        serializer: KSerializer<out IfKnown<*>>,
    ) {
        val codes = MeasureType.entries.map { "${it.code}" }
        val number = Regex("""\{"$type":([0-9]+),.*""")
        for (case in cases) {
            val result = runCatching { Json.decodeFromString(serializer, case.text("json")) }
            val code = number.matchEntire(case.text("json"))?.groupValues?.get(1)
            when {
                case.text("name") == "an unknown type" || case.reads?.text("type") in missingTypes -> {
                    assertEquals(IfKnown(null), result.getOrThrow(), case.text("name"))
                }

                case.reads != null -> {
                    assertTrue(result.getOrThrow().value != null, case.text("name"))
                }

                // Nothing can check the rest of an item of a type that is missing.
                code == null || code in codes -> {
                    assertTrue(result.exceptionOrNull() is SerializationException, case.text("name"))
                }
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
