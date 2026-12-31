plugins {
    id("kotlin-library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

description = "Types for the values that people record when they observe development"

dependencies {
    api(libs.kotlinx.serialization.json)
}

tasks.test {
    inputs
        .dir(rootProject.layout.projectDirectory.dir("test-data/indelvi-dotnet"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
