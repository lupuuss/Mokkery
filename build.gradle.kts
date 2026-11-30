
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

// The runtime build's bundle folders, see centralBundleElements in mokkery-runtime-build/build.gradle.kts
val runtimeCentralBundle = configurations.create("runtimeCentralBundle") {
    isCanBeConsumed = false
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(CentralBundleUsage))
}

dependencies {
    runtimeCentralBundle("$group:$RuntimeBuildDir")
}

// Uploaded by uploadCentralBundle. The filter matches vanniktech's defaults: Central doesn't want maven-metadata files
// or checksums of signatures (gradle/gradle#20232), and md5 and sha1 are enough.
val centralBundle = tasks.register<Zip>("centralBundle") {
    val publishTask = "publishAllPublicationsTo${CentralBundleRepository}Repository"
    dependsOn(provider { subprojects.mapNotNull { it.tasks.findByName(publishTask) } })
    val bundleDirs = files(provider { subprojects.map { it.centralBundleDir } }, runtimeCentralBundle)
    from(bundleDirs)
    exclude("**/maven-metadata*", "**/*.sha256", "**/*.sha512", "**/*.asc.md5", "**/*.asc.sha1")
    archiveFileName = "central-bundle-$version.zip"
    destinationDirectory = layout.buildDirectory
    // mokkery-publish signs only when a requested task name contains "CentralBundle", so an abbreviation
    // like `uCB` would build an unsigned bundle that the Portal rejects after the whole build
    doFirst {
        val checksums = setOf("asc", "md5", "sha1", "sha256", "sha512")
        val unsigned = bundleDirs
            .filter { it.isDirectory }
            .flatMap { dir -> dir.walk().filter { it.isFile }.map { it.relativeTo(dir) to it } }
            .filter { (_, file) -> file.extension !in checksums && !file.name.startsWith("maven-metadata") }
            .filterNot { (_, file) -> file.resolveSibling(file.name + ".asc").exists() }
        check(unsigned.isEmpty()) {
            "${unsigned.size} files in the bundle aren't signed, e.g. ${unsigned.first().first}. " +
                "Run centralBundle or uploadCentralBundle by its full name: an abbreviation doesn't turn signing on"
        }
    }
}

// Run by publish.yml. Uploads the bundle as one deployment and fails unless the Portal validates it.
// Credentials come from Gradle properties or local.properties: mavenCentralUsername and mavenCentralPassword.
// mokkery.centralPortalUrl points the upload at another server, e.g. a local fake for testing this task.
val uploadCentralBundle = tasks.register<CentralPortalUploadTask>("uploadCentralBundle") {
    bundle = centralBundle.flatMap { it.archiveFile }
    deploymentName = "dev.mokkery-$version"
    username = secretProperty("mavenCentralUsername")
    password = secretProperty("mavenCentralPassword")
    providers.gradleProperty("mokkery.centralPortalUrl").orNull?.let { portalUrl = it }
}

// Checked before anything runs, not after the long build that the bundle needs
gradle.taskGraph.whenReady {
    val version = project.version.toString()
    if (hasTask(centralBundle.get())) {
        check(!version.endsWith("-SNAPSHOT")) { "Maven Central doesn't accept snapshot version $version" }
    }
    if (hasTask(uploadCentralBundle.get())) {
        val missing = listOf("mavenCentralUsername" to uploadCentralBundle.get().username, "mavenCentralPassword" to uploadCentralBundle.get().password)
            .filterNot { (_, value) -> value.isPresent }
            .map { (name, _) -> name }
        check(missing.isEmpty()) { "Missing Maven Central credentials, set the properties: ${missing.joinToString()}" }
    }
}
