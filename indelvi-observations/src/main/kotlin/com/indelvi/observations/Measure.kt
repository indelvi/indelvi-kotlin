package com.indelvi.observations

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * A question that observations answer, such as how clearly a child says their name.
 *
 * The constructor throws `IllegalArgumentException` for a measure that Indelvi's services would refuse.
 *
 * @property id The ID that the observations of the measure also have.
 * @property type The type of value that they have.
 * @property uri The address that names the measure. The library does not check that it is a valid one.
 * @property level How much the values say. A count can have any level, an amount any but [MeasurementLevel.ABSOLUTE], and
 * the other types only [MeasurementLevel.NOMINAL] or [MeasurementLevel.ORDINAL].
 * @property name The name of the measure, which cannot be blank.
 * @property statement What the measure is about, in a sentence. It cannot be blank.
 * @property sequence The place of the measure when you show several, with the lowest first.
 * @property unit The unit of the values as a UCUM code, such as `min`, or `null` if the measure states none. Only the
 * levels [MeasurementLevel.INTERVAL] and [MeasurementLevel.RATIO] can have one. It is 1 to 64 ASCII characters without
 * spaces.
 * @property isExtensive Whether the values add up, as minutes of practice do. Do not show a total of other values. Only the
 * levels [MeasurementLevel.RATIO] and [MeasurementLevel.ABSOLUTE] can add up.
 */
@Serializable(with = MeasureSerializer::class)
public data class Measure(
    public val id: MeasureId,
    public val type: MeasureType,
    public val uri: String,
    public val level: MeasurementLevel,
    public val name: String,
    public val statement: String,
    public val sequence: UInt = 0u,
    public val unit: String? = null,
    public val isExtensive: Boolean = false,
) {
    init {
        require(!name.isBlankInDotNet()) { "The name of a measure cannot be blank." }
        require(!statement.isBlankInDotNet()) { "The statement of a measure cannot be blank." }
        require(level <= type.strongestLevel) { "The level of a measure cannot say more than its values do." }
        if (unit != null) {
            require(level == MeasurementLevel.INTERVAL || level == MeasurementLevel.RATIO) {
                "A measure at this level cannot have a unit."
            }
            require(unit.length in 1..MAX_UNIT_LENGTH && unit.all { it in '!'..'~' }) {
                "The unit of a measure must be 1 to 64 ASCII characters without spaces."
            }
        }
        require(!isExtensive || level >= MeasurementLevel.RATIO) { "The values at this level do not add up." }
    }
}

/** Reads and writes a [Measure] as the JSON object that Indelvi's services use. It supports only JSON. */
public object MeasureSerializer : KSerializer<Measure> by measures

private val measures =
    ObjectSerializer(
        "Measure",
        listOf("type", "id", "uri", "level", "name", "statement", "sequence", "unit", "extensive"),
        ::readMeasure,
        ::writeMeasure,
    )

private const val MAX_UNIT_LENGTH = 64

/** Names that .NET no longer writes, and still reads. */
private val retiredLevels =
    mapOf(
        "binary" to MeasurementLevel.NOMINAL,
        "cyclic_ratio" to MeasurementLevel.NOMINAL,
        "graded_membership" to MeasurementLevel.ORDINAL,
        "log_interval" to MeasurementLevel.ORDINAL,
        "amount" to MeasurementLevel.RATIO,
        "derived_ratio" to MeasurementLevel.RATIO,
        "extensive_ratio" to MeasurementLevel.RATIO,
        "count" to MeasurementLevel.ABSOLUTE,
    )

private val levels = MeasurementLevel.entries.associateBy { it.name.lowercase() } + retiredLevels

private fun readMeasure(json: JsonObject) =
    Measure(
        type = measureTypes.read(json, "type"),
        id = measureIds.read(json, "id"),
        uri = readText(json, "uri"),
        level = json.read("level", "the name of a measurement level") { levels[it.text()] },
        name = readText(json, "name"),
        statement = readText(json, "statement"),
        // Unlike the unit, .NET refuses `null` for these two.
        sequence = if ("sequence" in json) readSequence(json) else 0u,
        unit = json.readOrNull("unit", "text") { it.text() },
        isExtensive = "extensive" in json && json.read("extensive", "true or false") { it.trueOrFalse() },
    )

private fun readText(
    json: JsonObject,
    property: String,
): String = json.read(property, "text") { it.text() }

private fun readSequence(json: JsonObject): UInt =
    json.read("sequence", "a number from 0 to 4294967295") { element ->
        element.wholeNumber()?.takeIf { it in 0..UInt.MAX_VALUE.toLong() }?.toUInt()
    }

private fun writeMeasure(measure: Measure) =
    buildJsonObject {
        put("type", measure.type.code)
        put("id", measure.id.value)
        put("uri", measure.uri)
        put("level", measure.level.name.lowercase())
        put("name", measure.name)
        put("statement", measure.statement)
        if (measure.sequence != 0u) put("sequence", measure.sequence.toLong())
        if (measure.unit != null) put("unit", measure.unit)
        if (measure.isExtensive) put("extensive", true)
    }

/** What .NET counts as white space. Kotlin counts other characters, and Android counts one more. */
private val whiteSpace =
    ('\t'..'\r') + ('\u2000'..'\u200A') +
        listOf(' ', '\u0085', '\u00A0', '\u1680', '\u2028', '\u2029', '\u202F', '\u205F', '\u3000')

private fun String.isBlankInDotNet() = all { it in whiteSpace }
