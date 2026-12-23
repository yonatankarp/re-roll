package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.StoreShelves
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.IOException
import java.io.InputStream
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * The stores' "store" releases on GitHub. A public store's store.json comes from its download link on [site], which no
 * hourly limit holds; a private one's through [api], with its token, sent to [api] alone and never on to where the file
 * is redirected. Every address, and every one it redirects to, is fetched only where [trusted] allows, and no fetch
 * lasts longer than [idle] in all. Nothing that goes wrong is thrown: it is said.
 */
class GitHubStore(
    private val site: URI = URI.create("https://github.com"),
    private val api: URI = URI.create("https://api.github.com"),
    private val trusted: (URI) -> Boolean = ::onGitHub,
    private val idle: Duration = IDLE,
) : StoreShelves {
    private val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).connectTimeout(idle).build()

    override fun offer(repo: StoreRepo, token: String?): StoreOffer {
        val ends = System.nanoTime() + idle.toNanos()
        return try {
            offerOf(repo, fetched(repo, token, ends).decodeToString())
        } catch (refused: Refused) {
            StoreOffer.Unread(refused.said(repo), tokenRefused = refused.status == UNAUTHORIZED)
        } catch (failed: IOException) {
            StoreOffer.Unread("Couldn't download $STORE_INDEX from $repo: ${failed.message}", tokenRefused = false)
        } catch (notAnAddress: IllegalArgumentException) {
            StoreOffer.Unread("Couldn't download $STORE_INDEX from $repo: ${notAnAddress.message}", tokenRefused = false)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            StoreOffer.Unread("Couldn't download $STORE_INDEX from $repo: stopped", tokenRefused = false)
        }
    }

    private fun fetched(repo: StoreRepo, token: String?, ends: Long): ByteArray {
        if (token == null) return read(site.resolve("/$repo/releases/download/$TAG/$STORE_INDEX"), null, null, ends)
        val release = read(api.resolve("/repos/$repo/releases/tags/$TAG"), token, API_JSON, ends)
        val asset = assetOf(release.decodeToString()) ?: throw Refused(NOT_FOUND)
        return read(api.resolve("/repos/$repo/releases/assets/$asset"), token, BYTES, ends)
    }

    // Each redirect followed by hand, so none leads away from where [trusted] allows, and the token goes only to [api].
    private fun read(first: URI, token: String?, accept: String?, ends: Long): ByteArray {
        var url = first
        repeat(HOPS) {
            if (!trusted(url)) throw IOException("$url isn't where stores are")
            val request = HttpRequest.newBuilder(url).timeout(left(ends))
            accept?.let { request.header("Accept", it) }
            if (token != null && url.host == api.host && url.port == api.port) request.header("Authorization", "Bearer $token")
            val response = waited(client.sendAsync(request.build(), HttpResponse.BodyHandlers.ofInputStream()), ends)
            response.body().use { body ->
                when (val status = response.statusCode()) {
                    OK -> return limited(body, ends)
                    in REDIRECTS -> url = url.resolve(response.headers().firstValue("Location").orElseThrow { IOException("answered $status, leading nowhere") })
                    else -> throw Refused(status)
                }
            }
        }
        throw IOException("was redirected more than $HOPS times")
    }

    // The body read on a thread of its own, so a line that stalls is let go of once the fetch's time is up.
    private fun limited(body: InputStream, ends: Long): ByteArray {
        val reading = CompletableFuture.supplyAsync { body.readNBytes(LIMIT + 1) }
        val bytes = try {
            waited(reading, ends)
        } finally {
            body.close()
        }
        if (bytes.size > LIMIT) throw IOException("$STORE_INDEX was larger than $LIMIT bytes")
        return bytes
    }

    private fun <T> waited(future: CompletableFuture<T>, ends: Long): T = try {
        future.get(left(ends).toNanos(), TimeUnit.NANOSECONDS)
    } catch (_: TimeoutException) {
        future.cancel(true)
        throw IOException("took too long")
    } catch (failed: ExecutionException) {
        // A connection that took too long to open is told as any other wait that ran out (on Windows the loopback's
        // silent store times out connecting before the fetch's own time is up).
        when (val cause = failed.cause) {
            is HttpTimeoutException -> throw IOException("took too long", cause)
            else -> throw IOException(cause?.message ?: "failed", cause)
        }
    }

    private fun left(ends: Long): Duration {
        val left = ends - System.nanoTime()
        if (left <= 0) throw IOException("took too long")
        return Duration.ofNanos(left)
    }

    /** GitHub answered [status], which the player is told in words of their own. */
    private class Refused(val status: Int) : IOException("answered $status") {
        fun said(repo: StoreRepo): String = when (status) {
            UNAUTHORIZED -> "GitHub refused the token for $repo."
            FORBIDDEN -> "GitHub won't let this game read $repo right now. Try again later, or add a token."
            NOT_FOUND -> "$repo has no $STORE_INDEX in a \"$TAG\" release. If it's a private repo, add a token that can read it."
            else -> "Couldn't download $STORE_INDEX from $repo: GitHub answered $status."
        }
    }
}

/** The id of the asset named store.json in a release as GitHub's API describes it, or null. */
internal fun assetOf(release: String): Long? {
    val json = try {
        Json.parseToJsonElement(release)
    } catch (_: IllegalArgumentException) {
        return null
    }
    val assets = ((json as? JsonObject)?.get("assets") as? JsonArray) ?: return null
    return assets.firstNotNullOfOrNull { asset ->
        val entry = asset as? JsonObject
        val name = (entry?.get("name") as? JsonPrimitive)?.takeIf { it.isString }?.content
        (entry?.get("id") as? JsonPrimitive)?.takeIf { name == STORE_INDEX && !it.isString }?.content?.toLongOrNull()
    }
}

/** Whether [url] is where GitHub keeps a store: over HTTPS, on GitHub, its API or the hosts its downloads lead to. */
internal fun onGitHub(url: URI): Boolean = url.scheme == "https" && url.host in GITHUB

/** The release a store's files are in. */
private const val TAG = "store"

private const val OK = 200
private const val UNAUTHORIZED = 401
private const val FORBIDDEN = 403
private const val NOT_FOUND = 404
private val REDIRECTS = setOf(301, 302, 303, 307, 308)
private const val HOPS = 5
private const val API_JSON = "application/vnd.github+json"
private const val BYTES = "application/octet-stream"

// GitHub's own, its API, and where its release downloads redirect to.
private val GITHUB = setOf("github.com", "api.github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com")

// A store lists a few dozen packages in a few kilobytes; a release's description, with every asset, a few more.
private const val LIMIT = 1 shl 20

// No store is read for longer than this, so a line that never answers leaves the Store waiting no longer.
private val IDLE: Duration = Duration.ofSeconds(30)
