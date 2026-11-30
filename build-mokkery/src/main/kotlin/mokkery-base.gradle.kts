import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

val mokkeryBase = extensions.create<MokkeryBaseExtension>("mokkeryBase")
mokkeryBase.javaVersion.convention(JavaVersion.VERSION_1_8)

tasks.withType<JavaCompile>().configureEach {
    options.release.set(mokkeryBase.javaVersion.map { it.majorVersion.toInt() })
}
tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(mokkeryBase.javaVersion.map { JvmTarget.fromTarget(it.toString()) })
        freeCompilerArgs.add(mokkeryBase.javaVersion.map { "-Xjdk-release=$it" })
    }
}

listOf("org.jetbrains.kotlin.multiplatform", "org.jetbrains.kotlin.jvm").forEach { pluginId ->
    plugins.withId(pluginId) {
        extensions.getByType<KotlinProjectExtension>().jvmToolchain(17)
    }
}
