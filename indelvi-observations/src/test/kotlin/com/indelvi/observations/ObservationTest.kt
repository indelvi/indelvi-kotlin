package com.indelvi.observations

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ObservationTest {
    private val now = Instant.parse("2026-01-01T09:30:15.250Z")
    private val clarity = SpeechClarity.CLEAR

    private fun measure(type: MeasureType) =
        Measure(MeasureId(203_189_995_833), type, "https://example.org", MeasurementLevel.ORDINAL, "Name", "Statement")

    private fun record(
        time: Instant?,
        now: Instant = this.now,
    ) = Observation.create(measure(MeasureType.SPEECH_CLARITY), clarity, time = time, now = now)

    @Test
    fun `records an answer now`() {
        val observation = record(time = null)

        assertEquals(MeasureId(203_189_995_833), observation.measureId)
        assertEquals(clarity, observation.value)
        assertEquals(now, observation.time)
        assertNull(observation.recorded)
        assertNotEquals(observation.id, record(time = null).id)
        val current = Observation.create(measure(MeasureType.BINARY), Binary(true)).time
        assertTrue(current > Instant.now().minusSeconds(60) && current <= Instant.now())
    }

    @Test
    fun `records an earlier answer`() {
        val time = Instant.parse("2025-12-24T10:00:00Z")

        assertEquals(time, record(time).time)
        assertEquals(now, record(time).recorded)
        assertEquals(now, record(now).recorded)
    }

    @Test
    fun `refuses a time that is not possible`() {
        val first = Instant.parse("2000-01-01T00:00:00Z")
        val last = Instant.parse("9999-12-31T23:59:59.999Z")
        val limit = now.plusSeconds(60)
        assertEquals(first, record(first).time)
        assertEquals(last, record(time = null, now = last).time)
        assertEquals(limit, record(limit).time)

        assertFailsWith<IllegalArgumentException> { record(limit.plusMillis(1)) }
        assertFailsWith<IllegalArgumentException> { record(first.minusNanos(1)) }
        assertFailsWith<IllegalArgumentException> { record(time = null, now = last.plusMillis(1)) }
        assertFailsWith<IllegalArgumentException> { record(first, now = last.plusMillis(1)) }
        for (time in listOf(Instant.MIN, Instant.MAX)) {
            assertFailsWith<IllegalArgumentException> { record(time) }
            assertFailsWith<IllegalArgumentException> { record(time = null, now = time) }
        }
    }

    @Test
    fun `cuts a time to the millisecond`() {
        val time = now.plusNanos(999_999)

        assertEquals(now, record(time).time)
        assertEquals(now, record(time, now = time).recorded)
        assertEquals(now, record(time = null, now = time).time)
    }

    private val values =
        listOf(
            Binary(true),
            BehaviorFrequency.NEVER,
            Count(3),
            Amount(BigDecimal("4.5")),
            clarity,
            Completeness.PARTIAL,
        )
    private val sound = SpeechSound.fromText("t\u0361\u0283")!!
    private val parameters =
        listOf(null, sound, WordId(819_665_079_228), SentenceId(819_665_079_228), ChecklistItemId(819_665_079_228))

    @Test
    fun `refuses a value or a parameter of another type than the measure takes`() {
        val accepted =
            MeasureType.entries.flatMap { type ->
                values.flatMap { value ->
                    parameters.mapNotNull { parameter ->
                        runCatching { Observation.create(measure(type), value, parameter) }.getOrNull()
                    }
                }
            }

        // A count and an amount take no parameter, and each of the others takes all of them.
        assertEquals(MeasureType.entries, accepted.map { it.type })
        val rated = values.filter { it !is Count && it !is Amount }
        assertEquals(
            values.map { it to null }.toSet() + rated.flatMap { value -> parameters.map { value to it } },
            accepted.map { it.value to it.parameter }.toSet(),
        )
    }

    @Test
    fun `a stored count or amount cannot have a parameter`() {
        for (value in values) {
            val create = { Observation(ObservationId(1), MeasureId(203_189_995_833), value, now, parameter = sound) }
            if (value is Count || value is Amount) {
                assertFailsWith<IllegalArgumentException> { create() }
            } else {
                assertEquals(sound, create().parameter)
            }
        }
    }

    @Test
    fun `an error says which parameter the measure needs`() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                Observation.create(measure(MeasureType.BINARY_WORD), Binary(true), SentenceId(819_665_079_228))
            }

        assertEquals("The parameter for this measure must be the ID of a word.", error.message)
    }

    @Test
    fun `is equal to an observation with the same properties`() {
        val id = ObservationId(1)
        val measureId = MeasureId(203_189_995_833)
        val observation = Observation(id, measureId, clarity, now, now)

        val same = Observation(id, measureId, clarity, now.plusNanos(1), now)
        assertEquals(observation, same)
        assertEquals(observation.hashCode(), same.hashCode())
        val others =
            listOf(
                Observation(ObservationId(2), measureId, clarity, now, now),
                Observation(id, MeasureId(203_189_995_834), clarity, now, now),
                // Its code is also 90.
                Observation(id, measureId, Completeness.COMPLETE, now, now),
                Observation(id, measureId, clarity, now.minusMillis(1), now),
                Observation(id, measureId, clarity, now, null),
                Observation(id, measureId, clarity, now, now, WordId(819_665_079_228)),
            )
        for (other in others) assertNotEquals(observation, other)
    }

    @Test
    fun `a word and a sentence with the same number are not equal`() {
        val copies = parameters.map { Observation(ObservationId(1), MeasureId(203_189_995_833), clarity, now, now, it) }

        assertEquals(copies.size, copies.toSet().size)
        assertEquals(copies, copies.map { Json.decodeFromString<Observation>(Json.encodeToString(it)) })
    }

    @Test
    fun `works as part of other JSON`() {
        val list = listOf(record(time = null), record(now), null)

        val json = Json.encodeToString(list)

        assertEquals(list, Json.decodeFromString<List<Observation?>>(json))
        assertEquals(list, Json.decodeFromJsonElement(Json.parseToJsonElement(json)))
        val pretty = Json { prettyPrint = true }
        assertEquals(list, pretty.decodeFromString<List<Observation?>>(pretty.encodeToString(list)))
    }

    @Test
    fun `ignores properties that it does not know`() {
        val json = Json.encodeToString(record(time = null))
        val newer = json.dropLast(1) + ""","x":{"v":[1,{"d":2}]},"p":null,"p":1}"""

        assertEquals(json, Json.encodeToString(Json.decodeFromString<Observation>(newer)))
    }

    @Test
    fun `refuses a number that is not written as a whole one`() {
        val json = Json.encodeToString(Observation.create(measure(MeasureType.COUNT), Count(0), now = now))
        assertTrue(json.endsWith(""","v":0}"""))

        for (number in listOf("-0", "00", "+0", "0.0", "0e1", "\"0\"", "0x0", "")) {
            val wrong = json.dropLast(2) + number + "}"
            assertFailsWith<SerializationException>(wrong) { Json.decodeFromString<Observation>(wrong) }
        }
    }

    @Test
    fun `an error says which property is wrong`() {
        val json = """{"d":112,"i":1,"t":1767259815250,"r":1767259815250,"m":100000000112,"p":819665079228,"v":"1"}"""
        val properties = Json.parseToJsonElement(json) as JsonObject
        for (name in properties.keys) {
            val wrong = JsonObject(properties + (name to JsonObject(emptyMap())))

            val error =
                assertFailsWith<SerializationException> { Json.decodeFromJsonElement(Observation.serializer(), wrong) }

            assertTrue(error.message.orEmpty().startsWith("\"$name\": expected "), error.message)
        }
    }
}
