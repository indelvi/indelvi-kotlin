package com.indelvi.observations

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class MeasureTest {
    private val measure =
        Measure(
            id = MeasureId(100_000_002_010),
            type = MeasureType.AMOUNT,
            uri = "https://example.org/measures/reading",
            level = MeasurementLevel.RATIO,
            name = "Reading time",
            statement = "How long the learner reads.",
            unit = "min",
        )

    @Test
    fun `reads back what it writes`() {
        for (copy in listOf(measure, measure.copy(sequence = UInt.MAX_VALUE, unit = null, isExtensive = true))) {
            assertEquals(copy, Json.decodeFromString<Measure>(Json.encodeToString(copy)))
        }
    }

    @Test
    fun `refuses a level that says more than the values do`() {
        val strongest =
            mapOf(
                MeasureType.COUNT to MeasurementLevel.ABSOLUTE,
                MeasureType.AMOUNT to MeasurementLevel.RATIO,
            )
        for (type in MeasureType.entries) {
            for (level in MeasurementLevel.entries) {
                val create = { measure.copy(type = type, level = level, unit = null) }
                if (level <= (strongest[type] ?: MeasurementLevel.ORDINAL)) {
                    assertEquals(level, create().level)
                } else {
                    assertFailsWith<IllegalArgumentException>("$type $level") { create() }
                }
            }
        }
    }

    @Test
    fun `refuses other measures that NET refuses`() {
        val changes =
            listOf<(Measure) -> Measure>(
                { it.copy(name = "") },
                { it.copy(name = "\u0085\u00A0\u3000") },
                { it.copy(statement = " \t") },
                { it.copy(unit = "") },
                { it.copy(unit = "min s") },
                { it.copy(unit = "a".repeat(65)) },
                { it.copy(unit = "\u00B5m") },
                { it.copy(unit = "\u007F") },
                { it.copy(level = MeasurementLevel.ORDINAL) },
                { it.copy(level = MeasurementLevel.INTERVAL, isExtensive = true) },
            )
        for ((index, change) in changes.withIndex()) {
            assertFailsWith<IllegalArgumentException>("change $index") { change(measure) }
        }
    }

    @Test
    fun `counts the same characters as white space as NET`() {
        val expected =
            listOf(0x9..0xD, 0x20..0x20, 0x85..0x85, 0xA0..0xA0, 0x1680..0x1680, 0x2000..0x200A) +
                listOf(0x2028..0x2029, 0x202F..0x202F, 0x205F..0x205F, 0x3000..0x3000)

        val blank = (0..0xFFFF).filter { runCatching { measure.copy(name = it.toChar().toString()) }.isFailure }

        assertEquals(expected.flatten(), blank)
    }
}
