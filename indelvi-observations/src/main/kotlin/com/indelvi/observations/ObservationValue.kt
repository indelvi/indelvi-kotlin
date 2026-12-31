package com.indelvi.observations

import java.math.BigDecimal
import java.math.RoundingMode

/** What someone observed: one of the six types that Indelvi's services know. */
public sealed interface ObservationValue

/** Yes, which is `true`, or no. */
@JvmInline
public value class Binary(
    public val value: Boolean,
) : ObservationValue

/** How many things, from 0 to 9007199254740991. */
@JvmInline
public value class Count(
    public val value: Long,
) : ObservationValue {
    init {
        require(value in VALUES) { "A count must be from 0 to 9007199254740991." }
    }

    internal companion object {
        /** JavaScript can hold each of these exactly. */
        val VALUES = 0..MAX_SAFE_INTEGER
    }
}

/**
 * How many units, from 0 to less than 1000000000000. The measure says which unit.
 *
 * To make one from a `Double`, use `3.133.toBigDecimal()`. `BigDecimal(3.133)` is a slightly different number.
 */
public class Amount(
    value: BigDecimal,
) : ObservationValue {
    /** The number, rounded to the 28 or 29 digits that .NET keeps, so that an app and a service have the same one. */
    public val value: BigDecimal = value.roundAsInDotNet()

    init {
        require(this.value.signum() >= 0 && this.value < LIMIT) {
            "An amount must be from 0 to less than 1000000000000."
        }
    }

    /** Compares the numbers, so 1.5 is equal to 1.50. */
    override fun equals(other: Any?): Boolean = other is Amount && value.compareTo(other.value) == 0

    override fun hashCode(): Int = value.toDouble().hashCode()

    /** The number, without an exponent. */
    override fun toString(): String = value.toPlainString()

    private companion object {
        val LIMIT = BigDecimal(1_000_000_000_000)
        const val MAX_PLACES = 28
        const val MAX_BITS = 96

        /**
         * .NET holds a number as an integer of 96 bits with at most 28 decimal places. It can round an exact half the other
         * way, but it never has to round what this gives.
         */
        fun BigDecimal.roundAsInDotNet(): BigDecimal {
            // It rounds to zero. An exponent such as -999999999 would make `setScale` very slow.
            if (precision().toLong() - scale() < -MAX_PLACES) return BigDecimal.ZERO.setScale(MAX_PLACES)
            for (places in minOf(scale(), MAX_PLACES) downTo 0) {
                val rounded = setScale(places, RoundingMode.HALF_EVEN)
                if (rounded.unscaledValue().bitLength() <= MAX_BITS) return rounded
            }
            return this
        }
    }
}

internal const val MAX_SAFE_INTEGER = 9_007_199_254_740_991
