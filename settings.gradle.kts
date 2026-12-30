pluginManagement {
    includeBuild("build-logic")
}

plugins {
    // Downloads the JDK that the build uses, if this computer has none.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "indelvi-kotlin"

include("indelvi-observations")
