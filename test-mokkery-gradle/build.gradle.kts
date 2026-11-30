@file:Suppress("UnstableApiUsage")

plugins {
    id("mokkery-jvm")
    // Applies kotlin("jvm"), registers `functionalTest` and one `<version>FunctionalTest` task for each
    // version in `kotlin.compiler.plugin.devkit.testAgainst`
    id("org.jetbrains.kotlin.compiler.plugin.devkit.gradle-plugin")
}

pluginDevKit {
    // Nothing here ships, so this project doesn't need the DevKit runtime that `PluginInfo` uses
    addRuntimeDependency = false
    // Installs these, and the included build projects they come from, for the functional tests
    compilerPlugin(project(":mokkery-plugin"))
    companionLibrary("mokkery-runtime")
}

gradleTestKitSupport {
    // Not reachable from the companion library, so it has to be installed explicitly
    withIncludedBuildProjects("$RuntimeBuildDir:mokkery-coroutines")
}

// The DevKit test fixtures target Java 17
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
