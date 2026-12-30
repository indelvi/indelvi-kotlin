// The build of a published library: plain Kotlin that runs on Android.
// Where docs/agents/synced.json lists this file, it is a copy. Change it at the source, not in place.

import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.jvm")
    `maven-publish`
}

val libs = versionCatalogs.named("libs")

kotlin {
    explicitApi()
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors = true
        extraWarnings = true
    }
    // Compares the public API with the file in `api`. After a change, run `./gradlew updateKotlinAbi`.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

java {
    withSourcesJar()
}

val androidSignature = configurations.dependencyScope("androidSignature")
val androidSignatureFiles =
    configurations.resolvable("androidSignatureFiles") {
        extendsFrom(androidSignature.get())
    }

dependencies {
    androidSignature(variantOf(libs.findLibrary("android-signature").get()) { artifactType("signature") })
    testImplementation(kotlin("test"))
    testImplementation(platform(libs.findLibrary("junit-bom").get()))
    testImplementation(libs.findLibrary("junit-jupiter").get())
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val checkAndroidApi =
    tasks.register<CheckAndroidApi>("checkAndroidApi") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Checks that Android has every part of the Java library that this library uses."
        classes.from(sourceSets.main.map { it.output.classesDirs })
        libraries.from(configurations.compileClasspath)
        signature.from(androidSignatureFiles)
    }

tasks.check {
    dependsOn(checkAndroidApi)
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

val repositoryUrl = providers.gradleProperty("repositoryUrl")

publishing {
    publications.register<MavenPublication>("library") {
        from(components["java"])
        pom {
            name = project.name
            description = provider { project.description }
            url = repositoryUrl
            licenses {
                license {
                    name = "MIT"
                    url = "https://opensource.org/license/mit"
                }
            }
            scm {
                url = repositoryUrl
            }
        }
    }
    repositories {
        // `./gradlew publishAllPublicationsToBuildRepository` writes the packages here, to look at or to try.
        maven {
            name = "build"
            url = uri(rootProject.layout.buildDirectory.dir("repository"))
        }
    }
}
