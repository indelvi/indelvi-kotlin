plugins {
    id("kotlin-library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

description = "Types for the values that people record when they observe development"

dependencies {
    api(libs.kotlinx.serialization.core)
    testImplementation(libs.kotlinx.serialization.json)
}
