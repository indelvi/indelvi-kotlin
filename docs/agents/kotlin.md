<!-- Copied from axiotypic/standards standards/shared/docs/kotlin.md at v0.2.0. Change it there; the check-agent-standards action fails on local edits. If docs/agents/guides/kotlin.md exists, read it too: it adds to this guide and wins where it is more specific. -->

# Kotlin repositories

Use this guide to start a repository of Kotlin libraries for Android, or to change how one builds, checks or publishes.
The libraries are plain Kotlin, with no Android class, so their tests run without a device.

## Files to share

| File | What it does |
| --- | --- |
| `build-logic/src/main/kotlin/kotlin-library.gradle.kts` | Builds a library: the compiler's settings, tests, a record of the public API, a check for Android, and packages |
| `build-logic/src/main/kotlin/CheckAndroidApi.kt` | The check for Android, which `kotlin-library` needs |
| `build-logic/src/main/kotlin/ktlint.gradle.kts` | Checks the format of every Kotlin file. ktlint reads the `.editorconfig` block |

List them in `eng/data/agent-standards.json`. Apply `id("ktlint")` in the root `build.gradle.kts`, and
`id("kotlin-library")` in the one of each library. Each library also sets its `description`.

They take their versions from `gradle/libs.versions.toml`, which must have these names:

```toml
[libraries]
android-signature = { module = "com.toasttab.android:gummy-bears-api-29", version.ref = "androidSignature" }
animal-sniffer = { module = "org.codehaus.mojo:animal-sniffer", version.ref = "animalSniffer" }
junit-bom = { module = "org.junit:junit-bom", version.ref = "junit" }
junit-jupiter = { module = "org.junit.jupiter:junit-jupiter" }
kotlin-gradle-plugin = { module = "org.jetbrains.kotlin:kotlin-gradle-plugin", version.ref = "kotlin" }
ktlint-cli = { module = "com.pinterest.ktlint:ktlint-cli", version.ref = "ktlint" }
```

The number at the end of `gummy-bears-api-29` is the API level of the oldest version of Android to support.

Add `build-logic/build.gradle.kts`:

```kotlin
plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.animal.sniffer)
    implementation(libs.kotlin.gradle.plugin)
}
```

Add `build-logic/settings.gradle.kts`. This build does not see the repositories or the catalogue of the main one:

```kotlin
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}
```

In the main `settings.gradle.kts`, name that folder and the same repository, then `include` each library:

```kotlin
pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
```

Set `group`, `version` and `repositoryUrl` in `gradle.properties`, so that every library shares them.

## Versions

- **Kotlin.** An app's other tools can refuse a library that a newer Kotlin compiled. Hilt 2.61 reads libraries from
  Kotlin 2.4 and not from 2.5. Before you raise Kotlin, check the tools of the apps that use the libraries.
- **Gradle.** Commit the wrapper, with `distributionSha256Sum` in its properties.

## Commit IDs of 64 characters

Git, Gradle and GitHub Actions work with them. [JGit](https://github.com/eclipse-jgit/jgit/issues/73) does not, and many
Gradle plugins use it to read the history. Try a plugin before you rely on it if it takes a version from a tag, or checks
only the files that changed, as `ratchetFrom` in Spotless does.

## Workflows

- Set up Java 17, the version in `kotlin-library`, then Gradle with `gradle/actions/setup-gradle`. That action also checks
  that `gradle-wrapper.jar` is one that Gradle released. Then run `./gradlew build`.
- End with one job that needs all the others and fails unless each one passed. Require only that job in the ruleset.
- After a change to a public API, run `./gradlew updateKotlinAbi` on its own, then commit the file in `api`. The build
  fails until the two agree.
- `./gradlew publishAllPublicationsToBuildRepository` writes the packages to `build/repository`, to check them before a
  release.
