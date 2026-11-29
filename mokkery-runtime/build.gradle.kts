plugins {
    alias(libs.plugins.poko)
    alias(libs.plugins.kotlinx.atomicfu)
    id("mokkery-multiplatform")
    id("mokkery-publish")
}

kotlin {
    explicitApi()
    optInMokkeryDelicateAndInternals()
    compilerOptions {
        freeCompilerArgs.add("-Xverify-ir=error")
    }
}

dependencies {
    kotlinCompilerPluginClasspath("dev.mokkery:mokkery-plugin:$version")
    kotlinNativeCompilerPluginClasspath("dev.mokkery:mokkery-plugin:$version")
    commonMainApi(project(":mokkery-core"))
    commonMainCompileOnly(kotlin("stdlib"))
    commonTestImplementation(kotlin("test"))
}
