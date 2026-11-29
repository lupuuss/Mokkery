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

// The root build runs this through `includeBuildWithChecks`, so it must cover the runtime projects
apply(plugin = "base")
tasks.named("check") {
    dependsOn(subprojects.map { "${it.path}:check" })
}

// The root build delegates its publishing tasks here, see the root build script
listOf("publishAllPublicationsToMavenCentralRepository", "publishToMavenLocal").forEach { name ->
    val task = if (name in tasks.names) tasks.named(name) else tasks.register(name)
    task.configure {
        dependsOn(subprojects.map { "${it.path}:$name" })
    }
}
