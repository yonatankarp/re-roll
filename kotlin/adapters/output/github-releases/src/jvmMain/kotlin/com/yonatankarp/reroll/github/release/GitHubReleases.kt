package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.application.port.output.ReleaseSource
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * The game's releases on GitHub: the newest read from the latest.json at [latest], and each installer downloaded and
 * given only once its signature is [key]'s. Nothing that goes wrong on the way is thrown: it is said.
 */
class GitHubReleases(private val latest: URI, private val key: ReleaseKey) : ReleaseSource {
    private val client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(CONNECTING).build()

    override fun latest(): Latest = fetched(latest.toString(), READING_LATEST, HttpResponse.BodyHandlers.ofString()).fold(
        onSuccess = ::latestOf,
        onFailure = { Latest.Failed("latest.json couldn't be read: ${it.message}") },
    )

    override fun download(installer: Installer): Downloaded =
        fetched(installer.url, DOWNLOADING, HttpResponse.BodyHandlers.ofByteArray()).fold(
            onSuccess = { bytes -> if (key.signs(bytes, installer.signature)) Downloaded.Signed(bytes) else Downloaded.Tampered },
            onFailure = { Downloaded.Failed("${installer.url} couldn't be downloaded: ${it.message}") },
        )

    private fun <T> fetched(url: String, timeout: Duration, body: HttpResponse.BodyHandler<T>): Result<T> = try {
        val response = client.send(HttpRequest.newBuilder(URI.create(url)).timeout(timeout).build(), body)
        if (response.statusCode() == OK) Result.success(response.body()) else Result.failure(IOException("answered ${response.statusCode()}"))
    } catch (failed: IOException) {
        Result.failure(failed)
    } catch (notAnAddress: IllegalArgumentException) {
        Result.failure(notAnAddress)
    } catch (interrupted: InterruptedException) {
        Thread.currentThread().interrupt()
        Result.failure(interrupted)
    }
}

private const val OK = 200
private val CONNECTING: Duration = Duration.ofSeconds(10)
private val READING_LATEST: Duration = Duration.ofSeconds(20)

// An installer is a hundred megabytes or so; a slow line still gets it.
private val DOWNLOADING: Duration = Duration.ofMinutes(15)
