
plugins {
    alias(libs.plugins.dokka)
}

buildscript {
    repositories {
        mavenCentral()
        google()
        maven {
            url = uri("https://plugins.gradle.org/m2/")
        }
    }

    dependencies {
        classpath(":build-mokkery")
        classpath(libs.kotlin.plugin)
        classpath(libs.dokka.base)
    }
}

dokka {
    moduleName.set("Mokkery")
    moduleVersion.set(rootProject.version.toString().replace("-SNAPSHOT", "", ignoreCase = true))
    pluginsConfiguration.html {
        customAssets.from(rootProject.layout.projectDirectory.file("website/static/img/logo-icon.svg").asFile)
    }
    dokkaPublications.html {
        outputDirectory.set(rootProject.layout.projectDirectory.dir("website/static/api_reference"))
    }
    dependencies {
        dokka("dev.mokkery:mokkery-core:$version")
        dokka(project(":mokkery-core-tooling"))
        dokka("dev.mokkery:mokkery-runtime:$version")
        dokka("dev.mokkery:mokkery-coroutines:$version")
        dokka(project(":mokkery-gradle"))
    }
}

// Gradle doesn't select tasks by name in included builds, so the runtime build's publications are wired explicitly
listOf("publishAllPublicationsToMavenCentralRepository", "publishToMavenLocal").forEach { name ->
    val task = if (name in tasks.names) tasks.named(name) else tasks.register(name)
    task.configure {
        dependsOn(gradle.includedBuild(RuntimeBuildDir).task(":$name"))
    }
}
