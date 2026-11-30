plugins {
    kotlin("multiplatform")
    id("mokkery-base")
    id("org.jetbrains.kotlin.compiler.plugin.devkit.compiler-library")
    // no publishing - it's embedded into the plugin
}

kotlin {
    sourceSets.all {
        languageSettings.optIn("dev.mokkery.annotations.InternalMokkeryApi")
    }
    sourceSets.commonMain {
        kotlin.srcDir("src/main/kotlin")
        dependencies {
            implementation("dev.mokkery:mokkery-core:$version")
            implementation(project(":mokkery-core-tooling"))
        }
    }
}
