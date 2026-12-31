package com.indelvi.observations

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class RatingTest {
    @Test
    fun `writes each rating as its code and reads it back`() {
        check("[0,10,50,90]", BehaviorFrequency.entries)
        check("[10,50,90]", SpeechClarity.entries)
        check("[10,50,90]", Completeness.entries)
    }

    private inline fun <reified T> check(
        json: String,
        ratings: List<T>,
    ) {
        assertEquals(json, Json.encodeToString(ratings))
        assertEquals(ratings, Json.decodeFromString<List<T>>(json))
    }

    @Test
    fun `finds a rating from its code`() {
        for (rating in BehaviorFrequency.entries) assertEquals(rating, BehaviorFrequency.fromCode(rating.code))
        for (rating in SpeechClarity.entries) assertEquals(rating, SpeechClarity.fromCode(rating.code))
        for (rating in Completeness.entries) assertEquals(rating, Completeness.fromCode(rating.code))
    }

    @Test
    fun `an unknown or missing rating is never read as a real one`() {
        assertNull(BehaviorFrequency.fromCode(7))
        assertNull(SpeechClarity.fromCode(0))
        assertNull(Completeness.fromCode(0))
        assertNull(Json.decodeFromString<BehaviorFrequency?>("null"))
        // The last one is 10 if a program keeps only 32 bits of it.
        for (json in listOf("7", "-1", "null", "4294967306")) {
            assertFailsWith<SerializationException>(json) { Json.decodeFromString<BehaviorFrequency>(json) }
            assertFailsWith<SerializationException>(json) { Json.decodeFromString<SpeechClarity>(json) }
            assertFailsWith<SerializationException>(json) { Json.decodeFromString<Completeness>(json) }
        }
    }
}
