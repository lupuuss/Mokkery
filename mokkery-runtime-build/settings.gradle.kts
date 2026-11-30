@file:Suppress("UnstableApiUsage")

// Builds the libraries that consumers compile against (mokkery-core, mokkery-runtime, mokkery-coroutines)
// with the minimum supported Kotlin version, so their klibs stay readable by every supported compiler.
// A Gradle build can load only one Kotlin Gradle plugin version, hence the separate build.
rootProject.name = "mokkery-runtime-build"

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver") version "1.0.0"
    id("org.jetbrains.kotlin.compiler.plugin.devkit") version "0.2.1"
}

pluginDevKit {
    createVersionCatalogFrom("..")
}

// group and version come from the root gradle.properties, so a release changes them in one place
// The action is isolated, so it reads the file itself instead of capturing script state
gradle.lifecycle.beforeProject {
    val rootProperties = java.util.Properties()
    val file = isolated.rootProject.projectDirectory.file("../gradle.properties")
    providers.fileContents(file).asText.get().reader().use(rootProperties::load)
    group = rootProperties.getProperty("group")
    version = rootProperties.getProperty("version")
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

// On its own this build would resolve dev.mokkery:mokkery-plugin from Maven Central, the released plugin instead
// of the local one, and its tests would silently run against that
check(gradle.parent != null) {
    "mokkery-runtime-build is part of the root build: run its tasks from the repository root, " +
        "e.g. ./gradlew :mokkery-runtime-build:check, and open the root folder in the IDE"
}

includeBuild("../build-mokkery")

listOf("mokkery-core", "mokkery-runtime", "mokkery-coroutines").forEach {
    include(":$it")
    project(":$it").projectDir = file("../$it")
}
