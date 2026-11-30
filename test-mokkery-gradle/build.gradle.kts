@file:Suppress("UnstableApiUsage")

plugins {
    id("mokkery-jvm")
    id("org.jetbrains.kotlin.compiler.plugin.devkit.gradle-plugin")
}

pluginDevKit {
    addRuntimeDependency = false
    compilerPlugin(project(":mokkery-plugin"))
    companionLibrary("mokkery-runtime")
}

gradleTestKitSupport {
    withIncludedBuildProjects("$RuntimeBuildDir:mokkery-coroutines")
}

mokkeryBase {
    javaVersion = JavaVersion.VERSION_17
}

kotlin {
    optInMokkeryDelicateAndInternals()
}

dependencies {
    functionalTestRuntimeOnly(project(":mokkery-gradle"))
    functionalTestImplementation(project(":mokkery-core-tooling"))
    functionalTestImplementation(libs.kotlin.test.junit5)
    functionalTestImplementation("org.junit.jupiter:junit-jupiter-params")
    functionalTestRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    testLogging.showStandardStreams = true
}
