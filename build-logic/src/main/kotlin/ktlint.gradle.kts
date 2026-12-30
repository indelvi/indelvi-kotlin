// Checks the format and style of every Kotlin file in the repository. ktlint reads its settings from .editorconfig.
// Where docs/agents/synced.json lists this file, it is a copy. Change it at the source, not in place.

plugins {
    base
}

val ktlint = configurations.dependencyScope("ktlint")
val ktlintClasspath =
    configurations.resolvable("ktlintClasspath") {
        extendsFrom(ktlint.get())
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Attribute.of("org.jetbrains.kotlin.platform.type", String::class.java), "jvm")
        }
    }

dependencies {
    ktlint(versionCatalogs.named("libs").findLibrary("ktlint-cli").get())
}

// A folder can have an .editorconfig of its own, which changes the rules for the files in it.
val filesToRead =
    fileTree(layout.projectDirectory) {
        include("**/*.kt", "**/*.kts", "**/.editorconfig")
        exclude("**/build/**", "**/.gradle/**", "**/node_modules/**")
    }

fun JavaExec.runKtlint(vararg options: String) {
    classpath(ktlintClasspath)
    mainClass = "com.pinterest.ktlint.Main"
    inputs.files(filesToRead).withPathSensitivity(PathSensitivity.RELATIVE)
    args(*options, "--relative", "**/*.kt", "**/*.kts", "!**/build/**", "!**/node_modules/**")
    // ktlint 1.8 calls sun.misc.Unsafe and java.lang internals.
    jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
}

val checkFormat =
    tasks.register<JavaExec>("checkFormat") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Checks the format and style of the Kotlin files."
        runKtlint()
        val done = layout.buildDirectory.file("ktlint/done")
        outputs.file(done)
        doLast { done.get().asFile.writeText("") }
    }

tasks.check {
    dependsOn(checkFormat)
}

tasks.register<JavaExec>("format") {
    group = "formatting"
    description = "Corrects the format and style of the Kotlin files where it can."
    runKtlint("--format")
}
