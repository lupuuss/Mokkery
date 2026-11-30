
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
listOf("publishAllPublicationsToCentralBundleRepository", "publishToMavenLocal").forEach { name ->
    val task = if (name in tasks.names) tasks.named(name) else tasks.register(name)
    task.configure {
        dependsOn(gradle.includedBuild(RuntimeBuildDir).task(":$name"))
    }
}

// Uploaded by publish.yml. The filter matches vanniktech's defaults: Central doesn't want maven-metadata files
// or checksums of signatures (gradle/gradle#20232), and md5 and sha1 are enough.
tasks.register<Zip>("centralBundle") {
    val publishTask = "publishAllPublicationsToCentralBundleRepository"
    // A dependency by name means only this project's task, which covers just the runtime build
    dependsOn(publishTask, provider { subprojects.mapNotNull { it.tasks.findByName(publishTask) } })
    val version = version.toString()
    doFirst { check(!version.endsWith("-SNAPSHOT")) { "Maven Central doesn't accept snapshot version $version" } }
    from(centralBundleDir)
    exclude("**/maven-metadata*", "**/*.sha256", "**/*.sha512", "**/*.asc.md5", "**/*.asc.sha1")
    archiveFileName = "central-bundle-$version.zip"
    destinationDirectory = layout.buildDirectory
}
