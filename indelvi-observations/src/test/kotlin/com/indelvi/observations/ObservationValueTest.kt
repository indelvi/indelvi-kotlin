package com.indelvi.observations

import java.math.BigDecimal
import java.math.MathContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class ObservationValueTest {
    @Test
    fun `a count has the range of NET`() {
        assertEquals(0, Count(0).value)
        assertEquals(9_007_199_254_740_991, Count(9_007_199_254_740_991).value)
        for (value in listOf(-1, 9_007_199_254_740_992)) assertFailsWith<IllegalArgumentException> { Count(value) }
    }

    @Test
    fun `an amount has the range of NET`() {
        for (value in listOf("0", "-0", "0.1", "999999999999.9999999999999999")) {
            assertEquals(0, BigDecimal(value).compareTo(Amount(BigDecimal(value)).value))
        }
        // .NET rounds the last one up to the limit.
        for (value in listOf("-0.1", "1000000000000", "1E+999999999", "999999999999.99999999999999999")) {
            assertFailsWith<IllegalArgumentException>(value) { Amount(BigDecimal(value)) }
        }
    }

    @Test
    fun `an amount keeps the digits that NET does`() {
        val minutes = BigDecimal(100).divide(BigDecimal(60), MathContext(60))

        // In .NET, 100m / 60m gives this.
        assertEquals("1.6666666666666666666666666667", Amount(minutes).toString())
        // The digits are 2^96 - 1, which is the most that .NET can hold, and then 2^96.
        assertEquals("7.9228162514264337593543950335", Amount(BigDecimal("7.9228162514264337593543950335")).toString())
        assertEquals("7.922816251426433759354395034", Amount(BigDecimal("7.9228162514264337593543950336")).toString())
        assertEquals("1.50", Amount(BigDecimal("1.50")).toString())
        assertEquals("1500", Amount(BigDecimal("1.5E+3")).toString())
        assertEquals("0.0000001", Amount(BigDecimal("1E-7")).toString())
        assertEquals(Amount(BigDecimal.ZERO), Amount(BigDecimal("1E-999999999")))
    }

    @Test
    fun `equal amounts can have different zeros at the end`() {
        assertEquals(Amount(BigDecimal("1.5")), Amount(BigDecimal("1.50")))
        assertEquals(Amount(BigDecimal("1.5")).hashCode(), Amount(BigDecimal("1.50")).hashCode())
        assertEquals(Amount(BigDecimal("0")).hashCode(), Amount(BigDecimal("0.00")).hashCode())
        assertNotEquals(Amount(BigDecimal("1.5")), Amount(BigDecimal("1.51")))
        assertNotEquals<ObservationValue>(Amount(BigDecimal(3)), Count(3))
    }
}
