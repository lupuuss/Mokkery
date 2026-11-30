buildscript {
    repositories {
        mavenCentral()
        google()
        gradlePluginPortal()
    }
    dependencies {
        classpath(":build-mokkery")
        classpath(libs.kotlin.plugin.minimum)
    }
}

plugins {
    base
}

// The root build runs this through `includeBuildWithChecks`, so it must cover the runtime projects
tasks.check {
    dependsOn(subprojects.map { "${it.path}:check" })
}

// Hands the runtime projects' bundle folders to the root build, whose centralBundle zips them with its own.
// Resolving it there runs their publications, so the root build needs no path into this build.
configurations.consumable("centralBundleElements") {
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(CentralBundleUsage))
    subprojects.forEach { project ->
        outgoing.artifact(project.centralBundleDir) {
            builtBy("${project.path}:publishAllPublicationsTo${CentralBundleRepository}Repository")
        }
    }
}

// The root build delegates its publishing tasks here, see the root build script
listOf("publishAllPublicationsToCentralBundleRepository", "publishToMavenLocal").forEach { name ->
    val task = if (name in tasks.names) tasks.named(name) else tasks.register(name)
    task.configure {
        dependsOn(subprojects.map { "${it.path}:$name" })
    }
}
