# indelvi-observations

Types for the values that people record when they observe development.

| Type | What it holds |
| --- | --- |
| `BehaviorFrequency` | How often a person shows a behavior: `NEVER`, `EMERGING`, `DEVELOPING` or `ACHIEVED` |

```kotlin
import com.indelvi.observations.BehaviorFrequency

BehaviorFrequency.EMERGING.code                            // 10
BehaviorFrequency.fromCode(50)                             // DEVELOPING
BehaviorFrequency.fromCode(7)                              // null
BehaviorFrequency.EMERGING < BehaviorFrequency.DEVELOPING  // true
```

The JSON of a rating is its code. kotlinx.serialization throws `SerializationException` for a code that no rating has. A
rating that is missing or unknown is not the same as `NEVER`, so handle it as `null`.

## Size in an app

R8 needs no extra rules. The library adds more to an app that does not already use kotlinx.serialization. This is what it
added to the download of a small app that R8 had shrunk:

| What the app already used | Added |
| --- | --- |
| Nothing from kotlinx.serialization | 55 KB |
| kotlinx.serialization, for JSON | 27 KB |
| kotlinx.serialization, with a serializer of the app's own | 1 KB |
