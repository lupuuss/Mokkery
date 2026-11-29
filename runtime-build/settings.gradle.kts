@file:Suppress("UnstableApiUsage")

// Builds the libraries that consumers compile against (mokkery-core, mokkery-runtime, mokkery-coroutines)
// with the minimum supported Kotlin version, so their klibs stay readable by every supported compiler.
// A Gradle build can load only one Kotlin Gradle plugin version, hence the separate build.
// It includes the root build back to compile mokkery-runtime with the local mokkery-plugin.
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
    id("org.jetbrains.kotlin.compiler.plugin.devkit") version "0.1.0"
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

includeBuild("../build-mokkery")
includeBuild("..")

listOf("mokkery-core", "mokkery-runtime", "mokkery-coroutines").forEach {
    include(":$it")
    project(":$it").projectDir = file("../$it")
}
