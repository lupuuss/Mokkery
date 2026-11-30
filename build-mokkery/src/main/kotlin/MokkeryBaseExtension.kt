import org.gradle.api.JavaVersion
import org.gradle.api.provider.Property

abstract class MokkeryBaseExtension {
    /** The Java version that the project's JVM bytecode targets. Java 8 unless a project needs more. */
    abstract val javaVersion: Property<JavaVersion>
}
