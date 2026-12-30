package com.indelvi.observations

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BehaviorFrequencyTest {
    @Test
    fun `writes each rating as its code and reads it back`() {
        val json = Json.encodeToString(BehaviorFrequency.entries.toList())

        assertEquals("[0,10,50,90]", json)
        assertEquals(BehaviorFrequency.entries, Json.decodeFromString<List<BehaviorFrequency>>(json))
    }

    @Test
    fun `an unknown or missing rating is never read as NEVER`() {
        assertNull(BehaviorFrequency.fromCode(7))
        assertNull(Json.decodeFromString<BehaviorFrequency?>("null"))
        for (json in listOf("7", "-1", "null")) {
            assertFailsWith<SerializationException> { Json.decodeFromString<BehaviorFrequency>(json) }
        }
    }

    @Test
    fun `an error never quotes the JSON around a rating`() {
        for (rating in listOf("7", "\"text\"", "1.5", "99999999999", "true", "null", "[10]", "{\"a\":10}", "")) {
            val json = """{"name":"private","rating":$rating}"""

            val error = assertFailsWith<SerializationException>(rating) { Json.decodeFromString<Entry>(json) }

            assertTrue(generateSequence<Throwable>(error) { it.cause }.none { "private" in it.toString() }, rating)
        }
    }

    @Serializable
    private class Entry(
        val name: String,
        val rating: BehaviorFrequency,
    )
}
