import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrLink
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink

plugins {
    id("mokkery-multiplatform")
    alias(libs.plugins.kotlin.allopen)
}

allOpen {
    annotation("dev.mokkery.test.OpenForMokkery")
}

configureCompilerPlugin(
    MokkeryAttributes.PluginId,
    "ignoreFinalMembers" to "true",
    "stubs.allowConcreteClassInstantiation" to "true",
    "stubs.allowClassInheritance" to "true",
    "annotations.copyToMock" to """all - named("dev.mokkery.test.AnnotationB"|"dev.mokkery.test.AnnotationC")"""
)

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xverify-ir=error")
    }
    jvm {
        compilerOptions {
            freeCompilerArgs.add("-Xemit-jvm-type-annotations")
        }
    }
}

tasks.withType<KotlinNativeLink>().configureEach {
    toolOptions.freeCompilerArgs.add("-Xverify-ir=warning")
}

tasks.withType<KotlinJsIrLink>().configureEach {
    compilerOptions.freeCompilerArgs.add("-Xverify-ir=warning")
}

dependencies {
    kotlinCompilerPluginClasspath(project(":mokkery-plugin"))
    kotlinNativeCompilerPluginClasspath(project(":mokkery-plugin"))
    commonMainImplementation("dev.mokkery:mokkery-runtime:$version")
    commonMainImplementation("dev.mokkery:mokkery-coroutines:$version")
    commonTestImplementation(kotlin("test"))
    commonTestImplementation(libs.kotlinx.coroutines.test)
}
