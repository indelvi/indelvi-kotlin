package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/** How much the values of a measure say, from the least to the most. */
@Serializable(with = MeasurementLevelSerializer::class)
public enum class MeasurementLevel {
    /** The values name categories, which have no order. You can count them. */
    NOMINAL,

    /** The values have an order, but the steps between them are not equal. A median applies, and an average does not. */
    ORDINAL,

    /** The steps between the values are equal, but zero does not mean none, as in degrees Celsius. An average applies. */
    INTERVAL,

    /** Zero means none, as in minutes. You can also say that one value is twice another. */
    RATIO,

    /** The values need no unit, as in a count. */
    ABSOLUTE,
}

/** Reads and writes a [MeasurementLevel] as its name. */
public object MeasurementLevelSerializer : KSerializer<MeasurementLevel> by measurementLevels

internal val measurementLevels =
    TextSerializer(
        "MeasurementLevel",
        "the name of a measurement level",
        { text -> MeasurementLevel.entries.firstOrNull { it.name.lowercase() == text } },
        { it.name.lowercase() },
    )
