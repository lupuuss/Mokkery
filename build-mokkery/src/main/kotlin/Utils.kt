
import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.extra
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSetContainer
import org.jetbrains.kotlin.gradle.plugin.SubpluginOption
import org.jetbrains.kotlin.gradle.tasks.AbstractKotlinCompile
import org.jetbrains.kotlin.gradle.tasks.CompilerPluginOptions
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile
import java.util.*

@Suppress("UnstableApiUsage")
val Project.mokkeryRootDir: Directory
    get() = generateSequence(gradle) { it.parent }.last().rootProject.isolated.projectDirectory

// Every project that publishes for Maven Central puts its artifacts here, and centralBundle in the root build
// zips these folders of both builds into one bundle
val Project.centralBundleDir: Provider<Directory>
    get() = layout.buildDirectory.dir("central-bundle")

const val CentralBundleRepository = "CentralBundle"

// Usage attribute of the configuration that hands the runtime build's bundle folders to the root build
const val CentralBundleUsage = "mokkery-central-bundle"

/**
 * A secret from Gradle properties (`-P`, `ORG_GRADLE_PROJECT_*`, gradle.properties) or from local.properties.
 * Blank counts as missing: GitHub Actions turns a secret that isn't set into an empty string.
 */
fun Project.secretProperty(name: String): Provider<String> {
    val localProperties = providers
        .fileContents(mokkeryRootDir.file("local.properties"))
        .asText
        .map { text -> Properties().apply { load(text.reader()) }.getProperty(name).orEmpty() }
    return providers
        .gradleProperty(name)
        .filter { it.isNotBlank() }
        .orElse(localProperties)
        .filter { it.isNotBlank() }
}

const val RuntimeBuildDir = "mokkery-runtime-build"

@Suppress("UnstableApiUsage")
fun Project.loadLocalProperties() {
    val secretPropsFile = mokkeryRootDir.file("local.properties").asFile
    if (secretPropsFile.exists()) {
        secretPropsFile.reader().use {
            Properties().apply {
                load(it)
            }
        }.onEach { (name, value) ->
            extra[name.toString()] = value
        }
    }
}

fun Project.configureCompilerPlugin(id: String, vararg options: Pair<String, String>) {
    val compilerOptions = CompilerPluginOptions().apply {
        options.forEach { (name, value) ->
            addPluginArgument(id, SubpluginOption(name, value))
        }
    }
    tasks.withType<AbstractKotlinCompile<*>> {
        pluginOptions.add(compilerOptions)
    }
    tasks.withType<KotlinNativeCompile> {
        compilerPluginOptions.addPluginArgument(compilerOptions)
    }
}

fun KotlinSourceSetContainer.optInMokkeryDelicateAndInternals() {
    sourceSets.all {
        languageSettings.optIn("dev.mokkery.annotations.DelicateMokkeryApi")
        languageSettings.optIn("dev.mokkery.annotations.InternalMokkeryApi")
    }
}

fun HasConfigurableKotlinCompilerOptions<*>.setKotlinCompatibility(version: KotlinVersion) {
    compilerOptions {
        languageVersion.set(version)
        apiVersion.set(version)
    }
}
