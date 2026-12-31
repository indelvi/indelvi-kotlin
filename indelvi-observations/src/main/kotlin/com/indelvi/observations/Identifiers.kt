package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import java.security.SecureRandom
import kotlin.random.asKotlinRandom

/** The range of the IDs that .NET works out from text. */
private val SCALED_IDS = 100_000_000_001..999_999_999_999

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
        require(value in SCALED_IDS) { "The ID of a measure must be from 100000000001 to 999999999999." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()
}

/** Reads and writes a [MeasureId] as its number. */
public object MeasureIdSerializer : KSerializer<MeasureId> by measureIds

internal val measureIds =
    NumberSerializer(
        "MeasureId",
        "the ID of a measure",
        { if (it in SCALED_IDS) MeasureId(it) else null },
        MeasureId::value,
    )

/**
 * Identifies a word in one language with one meaning. Use the number that a service sends.
 *
 * @property value A number from 100000000001 to 999999999999.
 */
@Serializable(with = WordIdSerializer::class)
@JvmInline
public value class WordId(
    public val value: Long,
) : ObservationParameter {
    init {
        require(value in SCALED_IDS) { "The ID of a word must be from 100000000001 to 999999999999." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()
}

/** Reads and writes a [WordId] as its number. */
public object WordIdSerializer : KSerializer<WordId> by wordIds

internal val wordIds =
    NumberSerializer(
        "WordId",
        "the ID of a word",
        { if (it in SCALED_IDS) WordId(it) else null },
        WordId::value,
    )

/**
 * Identifies a sentence in one language with one meaning. Use the number that a service sends.
 *
 * @property value A number from 100000000001 to 999999999999.
 */
@Serializable(with = SentenceIdSerializer::class)
@JvmInline
public value class SentenceId(
    public val value: Long,
) : ObservationParameter {
    init {
        require(value in SCALED_IDS) { "The ID of a sentence must be from 100000000001 to 999999999999." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()
}

/** Reads and writes a [SentenceId] as its number. */
public object SentenceIdSerializer : KSerializer<SentenceId> by sentenceIds

internal val sentenceIds =
    NumberSerializer(
        "SentenceId",
        "the ID of a sentence",
        { if (it in SCALED_IDS) SentenceId(it) else null },
        SentenceId::value,
    )

/**
 * Identifies a checklist item, such as a word on a vocabulary checklist. Use the number that a service sends.
 *
 * @property value A number from 100000000001 to 999999999999.
 */
@Serializable(with = ChecklistItemIdSerializer::class)
@JvmInline
public value class ChecklistItemId(
    public val value: Long,
) : ObservationParameter {
    init {
        require(value in SCALED_IDS) { "The ID of a checklist item must be from 100000000001 to 999999999999." }
    }

    /** The digits of the number. */
    override fun toString(): String = value.toString()
}

/** Reads and writes a [ChecklistItemId] as its number. */
public object ChecklistItemIdSerializer : KSerializer<ChecklistItemId> by checklistItemIds

internal val checklistItemIds =
    NumberSerializer(
        "ChecklistItemId",
        "the ID of a checklist item",
        { if (it in SCALED_IDS) ChecklistItemId(it) else null },
        ChecklistItemId::value,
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
