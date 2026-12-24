package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.application.port.output.StoreIndex
import org.junit.jupiter.api.Timeout
import java.time.Duration
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Stores' lists read from GitHub on this machine: a public one, a private one read with its token, and lines that go wrong.
@Timeout(60)
class GitHubStoreTest {
    private val listing = """
        {"format": 1, "packages": [{"id": "lantern-road", "title": "The Lantern Road", "file": "lantern-road.zip", "size": 14,
          "sha256": "${"a".repeat(64)}", "parts": ["adventures/lantern-road"], "plugins": []}]}
    """.trimIndent()
    private val host = StoreHost(listing.encodeToByteArray(), token = "ghp_secret")
    private val offered = StoreIndex.Read(
        listOf(IndexedPackage(PackageId.of("lantern-road"), "The Lantern Road", listOf(PackageKind.Adventure), "lantern-road.zip", 14, "a".repeat(64), emptyList())),
    )
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val privateTales = StoreRepo.of("mere-press/private-tales")

    @AfterTest
    fun closeTheHost() = host.close()

    @Test
    fun `a public store is read from its release's download link`() {
        // Given
        val expected = offered

        // When
        val actual = github().index(tales, token = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a private store is read through the api with its token`() {
        // Given
        val expected = offered

        // When
        val actual = github().index(privateTales, token = "ghp_secret")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store's token goes to the api alone never on to where its file is`() {
        // Given
        val expected = false

        // When
        github().index(privateTales, token = "ghp_secret")
        val actual = host.authorized

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token github refuses is told as refused`() {
        // Given
        val expected = StoreIndex.Unread("GitHub refused the token for mere-press/private-tales.", tokenRefused = true)

        // When
        val actual = github().index(privateTales, token = "ghp_wrong")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store with no store release says so and asks for a token`() {
        // Given
        val expected = StoreIndex.Unread(
            "mere-press/private-tales has no store.json in a \"store\" release. If it's a private repo, add a token that can read it.",
            tokenRefused = false,
        )

        // When
        val actual = github().index(privateTales, token = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store away from github is never fetched`() {
        // Given
        val expected = StoreIndex.Unread(
            "Couldn't download store.json from oldroad-press/tales: ${host.site}/oldroad-press/tales/releases/download/store/store.json isn't where stores are",
            tokenRefused = false,
        )

        // When
        val actual = GitHubStore(host.site, host.api).index(tales, token = null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store that never answers is given up once its time is up`() {
        // Given
        val expected = StoreIndex.Unread("Couldn't download store.json from oldroad-press/silent: took too long", tokenRefused = false)

        // When
        val actual = github(Duration.ofMillis(500)).index(StoreRepo.of("oldroad-press/silent"), token = null)

        // Then
        assertEquals(expected, actual)
    }

    private fun github(idle: Duration = Duration.ofSeconds(10)) =
        GitHubStore(host.site, host.api, trusted = { it.scheme == "http" && it.host in LOOPBACK }, idle = idle)
}

/** The hosts GitHub on this machine answers at. */
internal val LOOPBACK = setOf("127.0.0.1", "localhost")
