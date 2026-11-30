@file:Suppress("UnstableApiUsage")

rootProject.name = "mokkery"

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver") version "1.0.0"
    id("org.jetbrains.kotlin.compiler.plugin.devkit") version "0.1.0"
}

toolchainManagement {
    jvm {
        javaRepositories {
            repository("foojay") {
                resolverClass.set(org.gradle.toolchains.foojay.FoojayToolchainResolver::class.java)
            }
        }
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
includeBuild("build-mokkery")
// Exposes the root projects to the included builds, so mokkery-runtime-build gets the local mokkery-plugin without including the root back
includeBuild(".")
pluginDevKit {
    includeBuildWithChecks("mokkery-runtime-build")
}
include(":mokkery-core-plugin")
include(":mokkery-core-tooling")
include(":mokkery-gradle")
include(":mokkery-plugin")
include(":test-mokkery")
include(":test-mokkery-gradle")
include(":test-mokkery-performance")
