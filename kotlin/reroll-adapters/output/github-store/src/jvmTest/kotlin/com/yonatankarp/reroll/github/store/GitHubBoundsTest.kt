package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import org.junit.jupiter.api.Timeout
import java.net.URI
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals

// The bounds a store's list is read within: its size, and the hosts it may come from or be redirected to.
@Timeout(60)
class GitHubBoundsTest {
    private val tales = StoreRepo.of("oldroad-press/tales")

    // A store.json of [size] bytes: a list of no packages, padded with spaces after it.
    private fun listingOf(size: Int): ByteArray {
        val listing = """{"format": 1, "packages": []}"""
        return (listing + " ".repeat(size - listing.length)).encodeToByteArray()
    }

    private fun readFrom(host: StoreHost, repo: StoreRepo = tales): StoreOffer = host.use {
        GitHubStore(it.site, it.api, trusted = { url -> url.scheme == "http" && url.host in LOOPBACK }, idle = Duration.ofSeconds(10)).offer(repo, token = null)
    }

    @Test
    fun `a store's list of exactly a mebibyte is read`() {
        // Given
        val expected = StoreOffer.Read(emptyList())

        // When
        val actual = readFrom(StoreHost(listingOf(MEBIBYTE), token = "ghp_secret"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store's list a byte over a mebibyte is not read`() {
        // Given
        val expected = StoreOffer.Unread("Couldn't download store.json from oldroad-press/tales: store.json was larger than 1048576 bytes", tokenRefused = false)

        // When
        val actual = readFrom(StoreHost(listingOf(MEBIBYTE + 1), token = "ghp_secret"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store redirected away from where stores are is not followed`() {
        // Given
        val expected = StoreOffer.Unread(
            "Couldn't download store.json from oldroad-press/astray: http://elsewhere.invalid/store.json isn't where stores are",
            tokenRefused = false,
        )

        // When
        val actual = readFrom(StoreHost(listingOf(MEBIBYTE), token = "ghp_secret"), StoreRepo.of("oldroad-press/astray"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `github's site its api and its download hosts are where stores are over https`() {
        // Given
        val hosts = listOf("github.com", "api.github.com", "objects.githubusercontent.com", "release-assets.githubusercontent.com")
        val expected = listOf(true, true, true, true)

        // When
        val actual = hosts.map { onGitHub(URI.create("https://$it/oldroad-press/tales")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `github over plain http is not where stores are`() {
        // Given
        val expected = false

        // When
        val actual = onGitHub(URI.create("http://github.com/oldroad-press/tales"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a host that only ends like github's is not where stores are`() {
        // Given
        val expected = false

        // When
        val actual = onGitHub(URI.create("https://notgithub.com/oldroad-press/tales"))

        // Then
        assertEquals(expected, actual)
    }
}

private const val MEBIBYTE = 1 shl 20
