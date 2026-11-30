@file:Suppress("UNUSED_VARIABLE")

import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion
import org.jetbrains.kotlin.gradle.targets.wasm.wasmtime.WasmtimeEnvSpec
import org.jetbrains.kotlin.gradle.targets.wasm.wasmtime.WasmtimePlugin
import org.jetbrains.kotlin.tooling.core.KotlinToolingVersion


plugins {
    kotlin("multiplatform")
    id("mokkery-base")
}

val isKgp25OrNewer = getKotlinPluginVersion()
    .let { KotlinToolingVersion(it) >= KotlinToolingVersion("2.5.0-dev-0") }

kotlin {

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("wasm") {
                withWasmJs()
                withWasmWasi()
            }
        }
    }

    jvm()

    js {
        browser()
        nodejs()
    }
    wasmJs {
        browser()
        nodejs()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmWasi {
        // wasmtime() is available since KGP 2.5; the runtime build uses the minimum supported KGP
        if (isKgp25OrNewer) wasmtime() else nodejs()
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    tvosArm64()
    tvosSimulatorArm64()

    watchosArm64()
    watchosSimulatorArm64()
    watchosDeviceArm64()

    macosArm64()

    mingwX64()

    linuxX64()
    linuxArm64()

    androidNativeArm32()
    androidNativeArm64()

    androidNativeX86()
    androidNativeX64()

    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
}

if (isKgp25OrNewer) {
    @OptIn(ExperimentalWasmDsl::class)
    plugins.withType<WasmtimePlugin> {
        the<WasmtimeEnvSpec>().version.set("50.0.1")
    }
}
