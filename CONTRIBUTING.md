# Contribute a change

For a bug, [open an issue](https://github.com/indelvi/indelvi-kotlin/issues/new/choose) or go straight to a pull
request. For a feature or a change to a public API, open an issue first and wait until a maintainer agrees. For a security
problem, follow the [security policy](SECURITY.md) instead.

## Set up

Install a JDK, version 17 or later, and Git 2.30 or later, which can read commit IDs of 64 characters. Then:

```shell
./gradlew build
```

This does what CI does, except for the test on Android, the checks of Markdown and spelling and the scan for security
problems. It downloads JDK 17 if you have another version. The parts are:

| Command | What it does |
| --- | --- |
| `./gradlew build` | Compiles the libraries, runs the tests and makes every check |
| `./gradlew test` | Runs the tests |
| `./gradlew format` | Corrects the format and style of the Kotlin files, where it can |
| `./gradlew updateKotlinAbi` | Updates the records of the public APIs. Run it on its own, before `build`. |
| `./gradlew checkAndroidApi` | Checks that the oldest supported version of Android has what the libraries use |
| `./gradlew -p android-test testOnAndroid` | Runs the tests on Android. [It needs a device](#test-on-android). |
| `pnpm install`, then `pnpm lint` | Checks Markdown and spelling. This needs Node.js 26 and [pnpm](https://pnpm.io/installation). |

`build-logic` holds the build that every library shares.

## Test on Android

`android-test` is an app that tests the libraries on a device. It is a build of its own, so that the libraries build
without the Android SDK. CI runs it on Android 10 and on a current version.

1. Install the Android SDK, for example with [Android Studio](https://developer.android.com/studio), and set
   `ANDROID_HOME` to its folder.
2. Start an emulator, or connect a phone with USB debugging turned on.
3. Run `./gradlew -p android-test testOnAndroid`.

It runs two checks:

- **The tests of every library.** They are the same tests that run on the PC. The launcher of JUnit 6 needs
  Java modules, which Android does not have, so `LibraryTests.kt` runs them. It knows `@Test` and `@TestFactory`, and
  fails for anything else.
- **An app that R8 has shrunk.** `AppTest.kt` uses the libraries as an app does.

## Rules

- **Public API.** `<library>/api/<library>.api` records what a library exports. After a change, run
  `./gradlew updateKotlinAbi` and commit the file, so that a reviewer sees it.
- **Android.** The libraries are plain Kotlin, so that their tests run without a device. Do not use an Android class.
- **Same behavior as the services.** A type has the same values and the same JSON as Indelvi's services. It refuses a
  value that it does not know, and never gives a missing one a meaning.
- **Dependencies.** A library has none at run time but kotlinx.serialization unless a maintainer agrees.
  `gradle/libs.versions.toml` holds the version of each tool and dependency.
- **Updates.** Dependabot opens a pull request each month for Gradle and its dependencies, one for the linters and one for
  the actions. It leaves out axiotypic/standards.
- **Kotlin version.** Keep to Kotlin 2.4 until apps can read libraries that a later version compiled. The catalog says
  what stops them. When you change to a later version, also change `.github/dependabot.yml`, which refuses Kotlin 2.5.
- **Errors.** A message says where a problem is. It never contains the data, which can be personal.
- **Tests.** A bug fix needs a test that fails without it.
- **Commits and pull requests.** Use [Conventional Commits](https://www.conventionalcommits.org/en/v1.0.0/), with the
  library as the scope, such as `fix(observations): …`. Mark a breaking change with `!` and explain it in the body. If AI
  wrote any of a pull request, say so in its description.

`docs/agents`, the skills, the files in `build-logic/src` and some files at the root are copies from
[axiotypic/standards](https://github.com/axiotypic/standards), which a check in CI protects. Change them there.

## Change the shared examples

`test-data/indelvi-dotnet` holds files from the .NET libraries, and `source.json` names them and the commit. Both
repositories test them. To change a case, change it there first. After it merges, copy the files from that commit, and
write its ID in `source.json`.

## Add a library

1. Copy `build.gradle.kts` from `indelvi-observations` to a folder with the name of the library, and change the
   description and the dependencies.
2. Add the library to `settings.gradle.kts`, and to the table in [README.md](README.md).
3. Write its `README.md`, then run `./gradlew updateKotlinAbi`.
4. Use the library in `AppTest.kt` in `android-test`, so that CI tries it after R8 has shrunk it.

Every library shares the version in `gradle.properties`, which follows [Semantic Versioning](https://semver.org). Before
1.0.0, a breaking change or a feature raises the second number, and a fix raises the third.
