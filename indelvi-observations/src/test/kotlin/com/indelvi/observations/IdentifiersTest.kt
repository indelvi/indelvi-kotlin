package com.indelvi.observations

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class IdentifiersTest {
    private val scaled = listOf<(Long) -> Any>(::MeasureId, ::WordId, ::SentenceId, ::ChecklistItemId)

    @Test
    fun `an ID has the range of NET`() {
        for (create in scaled) {
            for (value in listOf(100_000_000_001, 999_999_999_999)) assertEquals("$value", create(value).toString())
            for (value in listOf(0, 100_000_000_000, 1_000_000_000_000, -100_000_000_001)) {
                assertFailsWith<IllegalArgumentException> { create(value) }
            }
        }
        for (value in listOf(1, 9_007_199_254_740_991)) assertEquals("$value", ObservationId(value).toString())
        for (value in listOf(0, -1, 9_007_199_254_740_992)) {
            assertFailsWith<IllegalArgumentException> { ObservationId(value) }
        }
    }

    @Test
    fun `a random ID uses the whole range`() {
        val ids = List(1000) { ObservationId.random().value }

        assertEquals(1000, ids.toSet().size)
        // Each bit is set in about half of them. The chance that one is outside these limits is below 1 in a billion.
        for (bit in 0 until 53) assertTrue(ids.count { it shr bit and 1 == 1L } in 380..620, "bit $bit")
    }
}
