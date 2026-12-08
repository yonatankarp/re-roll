package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.application.port.output.ReleaseSource
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Flow
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * The game's releases on GitHub: the newest read from the latest.json at [latest], trusted only once its signature,
 * latest.json.sig beside it, is [key]'s; each installer downloaded and given only once its SHA-256 and size are the
 * ones that latest.json lists. Every address, and every one it redirects to, is fetched only where [trusted] allows.
 * No wait outlasts [idle] without a byte arriving, nor a download [longest] in all, and a thread interrupted stops
 * waiting at once. Nothing that goes wrong on the way is thrown: it is said.
 */
class GitHubReleases(
    private val latest: URI,
    private val key: ReleaseKey,
    private val trusted: (URI) -> Boolean = ::onGitHub,
    private val idle: Duration = IDLE,
    private val longest: Duration = LONGEST,
) : ReleaseSource {
    private val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(idle).build()

    override fun latest(): Latest {
        val listing = fetched(latest.toString(), LISTING_LIMIT, idle).getOrElse { return Latest.Failed("latest.json couldn't be read: ${it.message}") }
        val signature = fetched("$latest.sig", SIGNATURE_LIMIT, idle)
            .getOrElse { return Latest.Failed("latest.json.sig couldn't be read: ${it.message}") }
        // Nothing in latest.json is read, its version least of all, until the release key is seen to have signed it.
        if (!key.signs(listing, signature)) return Latest.Failed("latest.json isn't signed by the release key")
        return latestOf(listing.decodeToString())
    }

    override fun download(installer: Installer): Downloaded {
        val bytes = fetched(installer.url, installer.size, longest).getOrElse { failed ->
            return if (failed is TooLarge) Downloaded.Tampered else Downloaded.Failed("${installer.url} couldn't be downloaded: ${failed.message}")
        }
        // Never longer than listed, so the same SHA-256 is the same bytes.
        val listed = HexFormat.of().formatHex(MessageDigest.getInstance(SHA256).digest(bytes)) == installer.sha256
        return if (listed) Downloaded.Signed(bytes) else Downloaded.Tampered
    }

    private fun fetched(url: String, limit: Long, longest: Duration): Result<ByteArray> = try {
        Result.success(read(URI.create(url), limit, System.nanoTime() + longest.toNanos()))
    } catch (failed: IOException) {
        Result.failure(failed)
    } catch (notAnAddress: IllegalArgumentException) {
        Result.failure(notAnAddress)
    } catch (interrupted: InterruptedException) {
        Thread.currentThread().interrupt()
        Result.failure(interrupted)
    }

    // Each redirect followed by hand, so none leads away from where [trusted] allows.
    private fun read(first: URI, limit: Long, ends: Long): ByteArray {
        var url = first
        repeat(HOPS) {
            if (!trusted(url)) throw IOException("$url isn't where the game's releases are")
            // Each hop's headers waited for within what is left of the deadline, so redirects never stretch it.
            val left = ends - System.nanoTime()
            if (left <= 0) throw IOException("took too long")
            val waiting = Duration.ofNanos(minOf(idle.toNanos(), left))
            val response = client.send(HttpRequest.newBuilder(url).timeout(waiting).build(), HttpResponse.BodyHandlers.ofPublisher())
            Body().also(response.body()::subscribe).use { body ->
                when (val status = response.statusCode()) {
                    OK -> return body.read(limit, ends, idle)
                    in REDIRECTS -> url = url.resolve(response.headers().firstValue("Location").orElseThrow { IOException("answered $status, leading nowhere") })
                    else -> throw IOException("answered $status")
                }
            }
        }
        throw IOException("was redirected more than $HOPS times")
    }
}

/** Whether [url] is where GitHub keeps a release's files: over HTTPS, on GitHub or the hosts its downloads lead to. */
internal fun onGitHub(url: URI): Boolean = url.scheme == "https" && url.host in GITHUB

/** More bytes than what was fetched may be: past an installer's listed size, it is not the installer listed. */
private class TooLarge(limit: Long) : IOException("was larger than $limit bytes")

/** A response's body as it arrives, read by one thread that waits for each part no longer than it is let. */
private class Body : Flow.Subscriber<List<ByteBuffer>>, AutoCloseable {
    private val arrived = LinkedBlockingQueue<Part>()
    private val subscription = CompletableFuture<Flow.Subscription>()

    override fun onSubscribe(subscription: Flow.Subscription) {
        this.subscription.complete(subscription)
        subscription.request(1)
    }

    override fun onNext(item: List<ByteBuffer>) {
        arrived.add(Part.Bytes(item))
    }

    override fun onError(throwable: Throwable) {
        arrived.add(Part.Broken(throwable))
    }

    override fun onComplete() {
        arrived.add(Part.End)
    }

    /** The whole body, if it is no more than [limit] bytes, arrives before [ends] and never stalls for [idle]. */
    fun read(limit: Long, ends: Long, idle: Duration): ByteArray {
        val bytes = ByteArrayOutputStream()
        while (true) {
            val left = ends - System.nanoTime()
            if (left <= 0) throw IOException("took too long")
            when (val part = arrived.poll(minOf(idle.toNanos(), left), TimeUnit.NANOSECONDS)) {
                null -> throw IOException(if (System.nanoTime() >= ends) "took too long" else "stalled")
                Part.End -> return bytes.toByteArray()
                is Part.Broken -> throw IOException(part.cause.message, part.cause)
                is Part.Bytes -> {
                    part.buffers.forEach { buffer -> ByteArray(buffer.remaining()).also(buffer::get).let(bytes::write) }
                    if (bytes.size() > limit) throw TooLarge(limit)
                    subscription.getNow(null)?.request(1)
                }
            }
        }
    }

    /** Stops the body arriving, which lets the connection go; nothing, once all of it has. */
    override fun close() {
        subscription.thenAccept(Flow.Subscription::cancel)
    }

    private sealed interface Part {
        class Bytes(val buffers: List<ByteBuffer>) : Part

        class Broken(val cause: Throwable) : Part

        data object End : Part
    }
}

private const val OK = 200
private val REDIRECTS = setOf(301, 302, 303, 307, 308)
private const val HOPS = 5
private const val SHA256 = "SHA-256"

// GitHub's own, and where its release downloads redirect to (release-assets now, objects before it).
private val GITHUB = setOf("github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com")

// latest.json lists five installers in a kilobyte or so; its signature is 64 bytes.
private const val LISTING_LIMIT = 64L * 1024
private const val SIGNATURE_LIMIT = 1024L

// As long as a byte may take to come before a line is given up as stalled; latest.json must come in this in all.
private val IDLE: Duration = Duration.ofSeconds(30)

// An installer is a hundred megabytes or so; a slow line still gets it.
private val LONGEST: Duration = Duration.ofMinutes(30)
