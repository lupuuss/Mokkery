@file:Suppress("UnstableApiUsage")

import MokkeryAttributes.GitConnectionUrl
import MokkeryAttributes.GitDevConnectionUrl
import MokkeryAttributes.GitHttpsUrl
import MokkeryAttributes.GitIssuesUrl
import MokkeryAttributes.WebsiteUrl
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar
import java.net.URI

plugins {
    id("com.vanniktech.maven.publish")
    id("org.jetbrains.dokka")
}

loadLocalProperties()

dokka.dokkaSourceSets.configureEach {
    sourceLink {
        localDirectory = project.mokkeryRootDir.asFile
        remoteUrl = URI("${GitHttpsUrl}/tree/master")
        remoteLineSuffix ="#L"
    }
}

mavenPublishing {
    // An included build (the runtime build) doesn't get the requested task names, so they're taken from the outermost build
    val requestedTaskNames = generateSequence(gradle) { it.parent }.last().startParameter.taskNames
    val isCentralPublishing = requestedTaskNames.any { it.contains("CentralBundle", ignoreCase = true) }
    coordinates(project.group.toString(), project.name, project.version.toString())
    // keeps signing, source jar and doc jar configured only for Maven Central
    if (isCentralPublishing) {
        signAllPublications()
    } else {
        @Suppress("UnstableApiUsage")
        configureBasedOnAppliedPlugins(sourcesJar = SourcesJar.None(), javadocJar = JavadocJar.None())
    }
    pom {
        name.set(project.name)
        description.set(MokkeryAttributes.Description)
        url.set(WebsiteUrl)
        licenses {
            license {
                name.set("The Apache Software License, Version 2.0")
                url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("lupuuss")
                name.set("lupuuss")
            }
        }
        scm {
            url.set(GitHttpsUrl)
            connection.set(GitConnectionUrl)
            developerConnection.set(GitDevConnectionUrl)
        }
        issueManagement {
            url.set(GitIssuesUrl)
        }
    }
}

// Both builds publish here, and uploadCentralBundle uploads it to Maven Central as one deployment.
// vanniktech's own upload (publishToMavenCentral) would create a separate deployment for each build.
publishing.repositories.maven {
    name = CentralBundleRepository
    url = uri(centralBundleDir)
}

// Cleared before publishing, so files of an earlier run, e.g. of a renamed artifact, can't get into the bundle
val cleanCentralBundle = tasks.register<Delete>("cleanCentralBundle") {
    delete(centralBundleDir)
}

tasks.withType<PublishToMavenRepository>()
    .named { it.endsWith("To${CentralBundleRepository}Repository") }
    .configureEach { dependsOn(cleanCentralBundle) }
