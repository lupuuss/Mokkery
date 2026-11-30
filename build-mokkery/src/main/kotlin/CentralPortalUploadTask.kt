import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.work.DisableCachingByDefault
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Path
import java.time.Duration
import java.util.Base64
import java.util.UUID

/**
 * Uploads a bundle to the Maven Central Portal as one deployment and waits until the Portal has validated it.
 *
 * The task fails if validation fails, printing the Portal's errors, or if validation doesn't finish within [validationTimeout].
 * With `USER_MANAGED` (the default) a validated deployment still has to be published by hand in the Portal.
 * Once the upload went through, every failure says so: running the task again would create a second deployment.
 *
 * See https://central.sonatype.org/publish/publish-portal-api/
 */
@UntrackedTask(because = "Every run creates a new deployment on the Portal")
@DisableCachingByDefault(because = "Every run creates a new deployment on the Portal")
abstract class CentralPortalUploadTask : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val bundle: RegularFileProperty

    @get:Input
    abstract val deploymentName: Property<String>

    /** `USER_MANAGED` stops at `VALIDATED`, `AUTOMATIC` publishes a validated deployment right away. */
    @get:Input
    abstract val publishingType: Property<String>

    @get:Internal
    abstract val username: Property<String>

    @get:Internal
    abstract val password: Property<String>

    @get:Internal
    abstract val portalUrl: Property<String>

    @get:Internal
    abstract val pollInterval: Property<Duration>

    @get:Internal
    abstract val validationTimeout: Property<Duration>

    init {
        publishingType.convention("USER_MANAGED")
        portalUrl.convention("https://central.sonatype.com")
        pollInterval.convention(Duration.ofSeconds(10))
        validationTimeout.convention(Duration.ofMinutes(30))
    }

    // The client and the credentials live only in the action: task fields would be serialized by the configuration cache
    @TaskAction
    fun upload() {
        val user = username.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Missing Maven Central username, set the mavenCentralUsername property")
        val pass = password.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException("Missing Maven Central password, set the mavenCentralPassword property")
        val portal = Portal(
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build(),
            baseUrl = portalUrl.get().trimEnd('/'),
            authorization = "Bearer " + Base64.getEncoder().encodeToString("$user:$pass".toByteArray()),
        )
        val file = bundle.get().asFile.toPath()
        val deploymentId = try {
            portal.upload(file)
        } catch (e: IOException) {
            throw GradleException(
                "Upload of ${file.fileName} failed ($e). The Portal may still have received it: " +
                    "check ${portal.deploymentsUrl} before running this task again, or it creates a second deployment",
                e,
            )
        }
        logger.lifecycle("Uploaded ${file.fileName} as deployment $deploymentId, waiting for validation")
        try {
            portal.awaitValidation(deploymentId)
        } catch (e: Exception) {
            throw GradleException(
                "${e.message}\nDeployment $deploymentId was uploaded. Check it at ${portal.deploymentsUrl} " +
                    "and drop it there if needed: running this task again creates a second deployment",
                e,
            )
        }
    }

    private inner class Portal(
        private val client: HttpClient,
        private val baseUrl: String,
        private val authorization: String,
    ) {

        val deploymentsUrl = "$baseUrl/publishing/deployments"

        // Sent once and never retried, so a lost response can't turn into two deployments
        fun upload(file: Path): String {
            val boundary = "mokkery-" + UUID.randomUUID()
            val head = "--$boundary\r\n" +
                "Content-Disposition: form-data; name=\"bundle\"; filename=\"${file.fileName}\"\r\n" +
                "Content-Type: application/octet-stream\r\n\r\n"
            val body = HttpRequest.BodyPublishers.concat(
                HttpRequest.BodyPublishers.ofString(head),
                HttpRequest.BodyPublishers.ofFile(file),
                HttpRequest.BodyPublishers.ofString("\r\n--$boundary--\r\n"),
            )
            val query = "name=${deploymentName.get().urlEncoded()}&publishingType=${publishingType.get().urlEncoded()}"
            val request = request("/api/v1/publisher/upload?$query")
                .header("Content-Type", "multipart/form-data; boundary=$boundary")
                .timeout(Duration.ofMinutes(10))
                .POST(body)
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                throw GradleException("Upload failed with HTTP ${response.statusCode()}: ${response.body()}")
            }
            return response.body().trim()
        }

        fun awaitValidation(deploymentId: String) {
            val deadline = System.nanoTime() + validationTimeout.get().toNanos()
            var lastState: String? = null
            while (true) {
                val status = fetchStatus(deploymentId)
                val state = status["deploymentState"] as? String
                    ?: throw GradleException("Unexpected status of deployment $deploymentId: ${JsonOutput.toJson(status)}")
                if (state != lastState) logger.lifecycle("Deployment $deploymentId: $state")
                lastState = state
                when (state) {
                    "PENDING", "VALIDATING" -> Unit
                    "VALIDATED" -> {
                        logger.lifecycle("Validation passed. Publish the deployment at $deploymentsUrl")
                        return
                    }
                    "PUBLISHING", "PUBLISHED" -> {
                        logger.lifecycle("Validation passed, the deployment is $state")
                        return
                    }
                    "FAILED" -> throw GradleException(
                        "Validation of deployment $deploymentId failed:\n" +
                            JsonOutput.prettyPrint(JsonOutput.toJson(status["errors"]))
                    )
                    else -> throw GradleException("Unknown state $state of deployment $deploymentId")
                }
                if (System.nanoTime() > deadline) {
                    throw GradleException("Deployment $deploymentId is still $state after ${validationTimeout.get()}")
                }
                Thread.sleep(pollInterval.get().toMillis())
            }
        }

        // Reading the status is safe to repeat, so a dropped connection or a server error is retried a few times.
        // The JDK client doesn't retry a POST itself, and a server may close the connection idle between polls.
        private fun fetchStatus(deploymentId: String): Map<*, *> {
            val request = request("/api/v1/publisher/status?id=${deploymentId.urlEncoded()}")
                .timeout(Duration.ofMinutes(1))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build()
            val attempts = 3
            for (attempt in 1..attempts) {
                val failure = try {
                    val response = client.send(request, HttpResponse.BodyHandlers.ofString())
                    when (response.statusCode()) {
                        in 200..299 -> return JsonSlurper().parseText(response.body()) as Map<*, *>
                        in 500..599 -> "HTTP ${response.statusCode()}: ${response.body()}"
                        else -> throw GradleException(
                            "Status of deployment $deploymentId failed with HTTP ${response.statusCode()}: ${response.body()}"
                        )
                    }
                } catch (e: IOException) {
                    e.toString()
                }
                if (attempt == attempts) {
                    throw GradleException("Status of deployment $deploymentId failed $attempts times, last: $failure")
                }
                logger.warn("Status of deployment $deploymentId failed ($failure), retrying")
                Thread.sleep(pollInterval.get().toMillis())
            }
            error("unreachable")
        }

        private fun request(path: String): HttpRequest.Builder = HttpRequest
            .newBuilder(URI(baseUrl + path))
            .header("Authorization", authorization)
    }

    private fun String.urlEncoded() = URLEncoder.encode(this, Charsets.UTF_8)
}
