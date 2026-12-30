package com.indelvi.observations

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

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
}
