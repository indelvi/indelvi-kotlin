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

R8 needs no extra rules. In a small app that R8 had shrunk, this library added about 27 KB to the download. It added
about 1 KB if the app already had a serializer of its own, because the two use the same parts of kotlinx.serialization.
