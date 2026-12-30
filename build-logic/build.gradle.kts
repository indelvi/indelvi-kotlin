plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.animal.sniffer)
    implementation(libs.kotlin.gradle.plugin)
    implementation(libs.kotlin.serialization.plugin)
}
