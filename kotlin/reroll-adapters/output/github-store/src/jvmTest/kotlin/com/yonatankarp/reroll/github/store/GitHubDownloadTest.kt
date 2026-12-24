package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.Downloaded
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import org.junit.jupiter.api.Timeout
import java.security.MessageDigest
import java.time.Duration
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

// Packages' zips downloaded from GitHub on this machine, held to the size and SHA-256 their store lists.
@Timeout(60)
class GitHubDownloadTest {
    private val zip = "PK the lantern road".encodeToByteArray()
    private val host = StoreHost("{}".encodeToByteArray(), token = "ghp_secret", zips = mapOf("lantern-road.zip" to zip, "tale.zip" to zip))
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val privateTales = StoreRepo.of("mere-press/private-tales")
    private val unlike = Downloaded.Failed("The Lantern Road didn't download as the store lists it. Try again, or ask the store's owner to pack it again.")

    @AfterTest
    fun closeTheHost() = host.close()

    // The Lantern Road as a store lists it: its zip [file] of [size] bytes and SHA-256 [sha256].
    private fun theLanternRoad(file: String = "lantern-road.zip", size: Long = zip.size.toLong(), sha256: String = sha256Of(zip)) =
        IndexedPackage(PackageId.of("lantern-road"), "The Lantern Road", listOf(PackageKind.Adventure), file, size, sha256, emptyList())

    @Test
    fun `a public store's zip is downloaded from its release's download link`() {
        // Given
        val expected = zip

        // When
        val actual = (github().download(tales, token = null, theLanternRoad()) as? Downloaded.Zip)?.bytes

        // Then
        assertContentEquals(expected, actual)
    }

    @Test
    fun `a private store's zip is found in its release by name and downloaded with its token`() {
        // Given
        val expected = zip

        // When
        val actual = (github().download(privateTales, token = "ghp_secret", theLanternRoad(file = "tale.zip")) as? Downloaded.Zip)?.bytes

        // Then
        assertContentEquals(expected, actual)
    }

    @Test
    fun `a zip whose sha256 is not the one listed is refused`() {
        // Given
        val expected = unlike

        // When
        val actual = github().download(tales, token = null, theLanternRoad(sha256 = "b".repeat(64)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip longer than listed is refused`() {
        // Given
        val expected = unlike

        // When
        val actual = github().download(tales, token = null, theLanternRoad(size = zip.size - 1L))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip shorter than listed is refused`() {
        // Given
        val expected = unlike

        // When
        val actual = github().download(tales, token = null, theLanternRoad(size = zip.size + 1L))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip larger than the game can hold is refused before it is fetched`() {
        // Given
        val expected = Downloaded.Failed("The Lantern Road is larger than this game can install.")

        // When
        val actual = GitHubStore(host.site, host.api, trusted = { false }).download(tales, token = null, theLanternRoad(size = 3_000_000_000))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip the store's release lacks says so`() {
        // Given
        val expected = Downloaded.Failed(
            "oldroad-press/tales has no gone.zip in a \"store\" release. If it's a private repo, add a token that can read it.",
        )

        // When
        val actual = github().download(tales, token = null, theLanternRoad(file = "gone.zip"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip that stops coming is given up once a read waits too long`() {
        // Given
        val expected = Downloaded.Failed("Couldn't download The Lantern Road from oldroad-press/tales: took too long")

        // When
        val actual = github(Duration.ofMillis(500)).download(tales, token = null, theLanternRoad(file = "stalls.zip", size = 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip that takes longer in all than a wait is downloaded while each piece comes in time`() {
        // Given
        val idle = PAUSE.multipliedBy(2)
        val expected = DRIBBLED

        // When
        val dribbled = theLanternRoad(file = "dribbles.zip", size = DRIBBLED.size.toLong(), sha256 = sha256Of(DRIBBLED))
        val actual = (github(idle).download(tales, token = null, dribbled) as? Downloaded.Zip)?.bytes

        // Then
        assertContentEquals(expected, actual)
    }

    private fun github(idle: Duration = Duration.ofSeconds(10)) =
        GitHubStore(host.site, host.api, trusted = { it.scheme == "http" && it.host in LOOPBACK }, idle = idle)
}

private fun sha256Of(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
