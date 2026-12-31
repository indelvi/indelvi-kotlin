# indelvi-observations

Types for what people record when they observe development, and their JSON.

| Type | What it holds |
| --- | --- |
| `Measure` | A question that observations answer, such as how clearly a child says their name |
| `Observation` | What someone observed for a measure, and when |

A measure has a type, which says what its observations can hold:

| `MeasureType` | Value of an observation |
| --- | --- |
| `BINARY` | `Binary(true)` for yes, or `Binary(false)` for no |
| `BEHAVIOR_FREQUENCY` | `BehaviorFrequency`: `NEVER`, `EMERGING`, `DEVELOPING` or `ACHIEVED` |
| `SPEECH_CLARITY` | `SpeechClarity`: `UNCLEAR`, `DEVELOPING` or `CLEAR` |
| `COMPLETENESS` | `Completeness`: `PARTIAL`, `DEVELOPING` or `COMPLETE` |
| `COUNT` | `Count(3)`, for a number of things |
| `AMOUNT` | `Amount("1.5".toBigDecimal())`, for a number of units |

Measures about one word, sentence, speech sound or checklist item have types of their own. The library does not have
those yet, so [read a list](#read-a-list) in a way that allows for them.

## Record an observation

```kotlin
import com.indelvi.observations.Measure
import com.indelvi.observations.Observation
import com.indelvi.observations.SpeechClarity
import kotlinx.serialization.json.Json

val measure = Json.decodeFromString<Measure>(
    """
    {
      "type": 3001,
      "id": 100000003001,
      "uri": "https://example.org/measures/name",
      "level": "ordinal",
      "name": "Says their name",
      "statement": "How clearly the child says their name."
    }
    """,
)

val observation = Observation.create(measure, SpeechClarity.DEVELOPING)

Json.encodeToString(observation)
// {"d":3001,"i":5120925302513791,"t":1767259815250,"m":100000003001,"v":50}
```

`create` throws `IllegalArgumentException` if the measure takes another type of value. It gives the observation a random
ID. Keep the ID if you send the observation again.

For something that happened earlier, give the time. The observation then also has the time of recording. Each time is a
`java.time.Instant`:

```kotlin
Observation.create(measure, SpeechClarity.CLEAR, time = Instant.parse("2025-12-24T10:00:00Z"))
```

## Show an observation

`ObservationValue` is sealed, so the compiler checks that a `when` handles every type of value:

```kotlin
val text = when (val value = observation.value) {
    is Binary -> if (value.value) "Yes" else "No"
    is Count -> value.value.toString()
    is Amount -> value.value.toPlainString() + " " + measure.unit.orEmpty()
    is BehaviorFrequency -> getString(value.label)
    is SpeechClarity -> getString(value.label)
    is Completeness -> getString(value.label)
}
```

Here, `label` is a property of the app's own, with the text for each rating.

- **Order.** The ratings of a type go from the lowest to the highest, so `NEVER < EMERGING` is true. Do not average
  them: the steps between them are not equal.
- **Totals.** Show a total only if the measure's `isExtensive` is true.
- **Equal amounts.** `Amount` keeps the zeros at the end of a number, so 1.50 stays 1.50. It is still equal to 1.5.

## Read and write JSON

The JSON of a measure or an observation is the same as in Indelvi's services. Outside those two objects:

| Type | JSON |
| --- | --- |
| `BehaviorFrequency`, `SpeechClarity`, `Completeness` | The code of the rating, such as `50` |
| `MeasureId`, `ObservationId` | The number |
| `MeasureType`, `MeasurementLevel` | The name in lowercase, such as `"behavior_frequency"` |

**Unknown values.** Reading throws `SerializationException` for a value that the library does not know. To look up the
code of a rating yourself, use `fromCode`, such as `SpeechClarity.fromCode(50)`. It returns `null` for a code that no
rating has. A missing or unknown rating is not the lowest one, so handle it as `null`.

**Errors.** Observations can be personal. An error from one of these types names the property and never quotes the JSON.
An error from kotlinx.serialization, for the classes and lists around them, does quote it. To stop that, set
`exceptionsWithDebugInfo`:

```kotlin
val json = Json { exceptionsWithDebugInfo = false }
```

## Read a list

A service can send types that are newer than your app. One of them would stop the app from reading the rest of a list,
so read a list of `IfKnown`:

```kotlin
val received = Json.decodeFromString<List<IfKnown<Observation>>>(json)

val observations = received.mapNotNull { it.value }
val isComplete = received.all { it.value != null }
```

- **Tell people when something is missing.** If `isComplete` is false, a total or a chart of the observations can be
  wrong.
- **Only an unknown type is skipped.** Anything else that is wrong with an item is still an error.
- **Keep the original JSON** if you store what you receive. `IfKnown` does not hold the items that it skips, and throws
  `SerializationException` if you write one.

## Differences from .NET

The tests use the same examples as Indelvi's services. These cases differ:

- The library does not check that the `uri` of a measure is a valid one. .NET does.
- The library ignores every property that it does not know. .NET refuses one with a name that starts with `$`, or with a
  value that is not JSON, such as `01`.
- .NET refuses a list that has an unknown type. `IfKnown` skips only that item.
- An amount with more digits than .NET can hold is rounded to those that it can. If the rest is exactly a half, the last
  digit can differ from the one in .NET. .NET never has to round what the library writes.
- A rating or an ID outside a measure or an observation can also be a number in quotes. kotlinx.serialization needs that
  for the keys of a map.

## Size in an app

R8 needs no extra rules. The library adds more to an app that does not already use kotlinx.serialization. This is what
it added to the download of a small app that R8 had shrunk:

| What the app already used | Added |
| --- | --- |
| Nothing from kotlinx.serialization | 81 KB |
| kotlinx.serialization, for JSON | 55 KB |
| kotlinx.serialization, with a serializer of the app's own | 28 KB |
