package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.security.SecureRandom
import kotlin.random.asKotlinRandom

/**
 * Identifies a measure. Use the number that a service sends.
 *
 * @property value A number from 100000000001 to 999999999999.
 */
@Serializable(with = MeasureIdSerializer::class)
@JvmInline
public value class MeasureId(
    public val value: Long,
) {
    init {
        require(value in VALUES) { "The ID of a measure must be from 100000000001 to 999999999999." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()

    internal companion object {
        val VALUES = 100_000_000_001..999_999_999_999
    }
}

/** Reads and writes a [MeasureId] as its number. */
public object MeasureIdSerializer : KSerializer<MeasureId> by measureIds

internal val measureIds =
    NumberSerializer(
        "MeasureId",
        "the ID of a measure",
        { if (it in MeasureId.VALUES) MeasureId(it) else null },
        MeasureId::value,
    )

/**
 * Tells an observation from the others that have the same source.
 *
 * @property value A number from 1 to 9007199254740991.
 */
@Serializable(with = ObservationIdSerializer::class)
@JvmInline
public value class ObservationId(
    public val value: Long,
) {
    init {
        require(value in VALUES) { "The ID of an observation must be from 1 to 9007199254740991." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()

    public companion object {
        internal val VALUES = 1..MAX_SAFE_INTEGER

        /** Creates a random ID, for a new observation. */
        public fun random(): ObservationId =
            // Android can start two apps with the same seed for the default generator.
            ObservationId(SecureRandom().asKotlinRandom().nextLong(VALUES.first, VALUES.last + 1))
    }
}

/** Reads and writes a [ObservationId] as its number. */
public object ObservationIdSerializer : KSerializer<ObservationId> by observationIds

internal val observationIds =
    NumberSerializer(
        "ObservationId",
        "the ID of an observation",
        { if (it in ObservationId.VALUES) ObservationId(it) else null },
        ObservationId::value,
    )
