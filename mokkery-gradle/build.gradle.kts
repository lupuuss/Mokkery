@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("mokkery-jvm")
    id("mokkery-publish")
    id("org.jetbrains.kotlin.compiler.plugin.devkit.gradle-plugin")
    alias(libs.plugins.gradle.portal.publish)
}

dependencies {
    compileOnly(kotlin("gradle-plugin"))
    compileOnly(libs.kotlin.stdlib)
    api("dev.mokkery:mokkery-core:$version")
    api(project(":mokkery-core-tooling"))
}

// The DevKit runtime that `DevKitSupportPlugin` comes from targets Java 17
mokkeryBase {
    javaVersion = JavaVersion.VERSION_17
}

kotlin {
    explicitApi()
    setKotlinCompatibility(KotlinVersion.KOTLIN_2_2)
    sourceSets.all {
        languageSettings.optIn("dev.mokkery.annotations.InternalMokkeryApi")
    }
}

pluginDevKit {
    compilerPlugin(project(":mokkery-plugin"))
    companionLibrary("mokkery-runtime")
}

gradlePlugin {
    website.set(MokkeryAttributes.WebsiteUrl)
    vcsUrl.set(MokkeryAttributes.GitVscUrl)
    plugins {
        create("mokkery") {
            id = MokkeryAttributes.PluginId
            displayName = MokkeryAttributes.DisplayName
            description = MokkeryAttributes.Description
            version = project.version
            implementationClass = "dev.mokkery.gradle.MokkeryGradlePlugin"
            tags.set(
                listOf(
                    "kotlin",
                    "mock",
                    "test",
                    "kotlin-multiplatform",
                    "kotlin-compiler-plugin"
                )
            )
        }
    }
}
