# indelvi-kotlin

Indelvi's open-source Kotlin libraries for Android. An app uses them to share data with Indelvi's services.

| Library | What it does |
| --- | --- |
| [`indelvi-observations`](indelvi-observations/README.md) | Types for what people record when they observe development, and their JSON |

The libraries have not reached version 1.0.0, so a new release can change an API. The
[release notes](https://github.com/indelvi/indelvi-kotlin/releases) describe each breaking change.

## Use a library

The libraries are not in a Maven repository yet. You can build them with your app instead. Clone this repository next to
it, then add this line to the app's `settings.gradle.kts`:

```kotlin
includeBuild("../indelvi-kotlin")
```

Then add a library to the `dependencies` of a module. Gradle takes it from the clone, whatever version you give:

```kotlin
implementation("com.indelvi:indelvi-observations:0.1.0")
```

All libraries share one version. If you use several, give them all the same version. Only the latest release is
supported.

## What the libraries need

- Android 10 (API level 29) or later. They are plain Kotlin, so they also run on Java 17 or later.
- Kotlin 2.4 or later.

[axiotypic-kotlin](https://github.com/axiotypic/axiotypic-kotlin) has the libraries for data frames.

## Contribute

See the [contributor guide](CONTRIBUTING.md) and the [security policy](SECURITY.md). The code has the
[MIT license](LICENSE). A library with material from someone else has a `THIRD-PARTY-NOTICES.txt` in its JAR file.
