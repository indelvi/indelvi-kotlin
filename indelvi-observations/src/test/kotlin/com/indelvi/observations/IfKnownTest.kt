package com.indelvi.observations

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class IfKnownTest {
    private val first = observation(1)
    private val last = observation(2)

    private fun observation(id: Long) =
        Observation(
            ObservationId(id),
            MeasureId(203_189_995_833),
            SpeechClarity.CLEAR,
            Instant.parse("2026-01-01T09:30:15.250Z"),
        )

    /** Reads a list that has [item] between two observations. */
    private fun read(item: String) =
        Json.decodeFromString<List<IfKnown<Observation>>>(
            "[${Json.encodeToString(first)},$item,${Json.encodeToString(last)}]",
        )

    @Test
    fun `an unknown type does not stop the other observations`() {
        val items =
            listOf(
                """{"d":102}""",
                // A type of the future can have other properties and values.
                """{"d":102,"i":"a","t":null,"v":{"x":[1,{"d":101}]},"z":"}],"}""",
                """{"d":-1}""",
                """{"d":9223372036854775807}""",
            )
        for (item in items) assertEquals(listOf(first, null, last), read(item).map { it.value }, item)
    }

    @Test
    fun `an unknown type does not stop the other measures`() {
        val measure =
            Measure(MeasureId(100_000_000_101), MeasureType.BINARY, "", MeasurementLevel.NOMINAL, "Name", "Statement")
        val json = """[{"type":102},${Json.encodeToString(measure)}]"""

        val expected = listOf(IfKnown(null), IfKnown(measure))
        assertEquals(expected, Json.decodeFromString<List<IfKnown<Measure>>>(json))
        assertEquals(expected, Json.decodeFromJsonElement<List<IfKnown<Measure>>>(Json.parseToJsonElement(json)))
    }

    @Test
    fun `any other problem is still an error`() {
        val known = Json.encodeToString(first)
        val items =
            listOf(
                known.replace(":90}", ":91}"),
                known.replace("\"i\":1,", ""),
                known.replace("\"i\":1,", "\"i\":0,"),
                """{"d":"102"}""",
                """{"d":102.0}""",
                """{"d":null}""",
                """{"d":102,"d":102}""",
                """{"i":1,"d":102}""",
                """{"d":102""",
                "{}",
                "102",
                "null",
                "[]",
            )
        for (item in items) assertFailsWith<SerializationException>(item) { read(item) }
    }

    @Test
    fun `without this type an unknown type is an error that says so`() {
        val error = assertFailsWith<SerializationException> { Json.decodeFromString<Observation>("""{"d":102}""") }

        assertEquals("\"d\": this version of the library does not know the type.", error.message)
    }

    @Test
    fun `writes a known item as it is and refuses an unknown one`() {
        assertEquals(Json.encodeToString(first), Json.encodeToString(IfKnown(first)))
        assertFailsWith<SerializationException> { Json.encodeToString(IfKnown<Observation>(null)) }
    }

    @Test
    fun `refuses to hold anything but a measure or an observation`() {
        // The unknown type is inside the list here, so nothing says that the rest of the list is right.
        assertFailsWith<IllegalArgumentException> {
            Json.decodeFromString<IfKnown<List<Observation>>>("""[{"d":102}]""")
        }
        assertFailsWith<IllegalArgumentException> { Json.decodeFromString<IfKnown<String>>("\"a\"") }
    }

    @Test
    fun `works in a class of the app`() {
        val json = """{"observations":[{"d":102},${Json.encodeToString(first)}],"next":null}"""

        val page = Json.decodeFromString<Page>(json)

        assertEquals(listOf(first), page.observations.mapNotNull { it.value })
        assertTrue(page.observations.any { it.value == null })
        assertEquals(page.observations, Json.decodeFromJsonElement<Page>(Json.parseToJsonElement(json)).observations)
    }

    @Serializable
    private class Page(
        val observations: List<IfKnown<Observation>>,
        val next: String?,
    )
}
