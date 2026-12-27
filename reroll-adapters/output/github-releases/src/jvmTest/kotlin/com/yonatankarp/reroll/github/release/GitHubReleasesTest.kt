package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Latest
import com.yonatankarp.reroll.kernel.version.Version
import org.junit.jupiter.api.Timeout
import java.net.URI
import java.security.MessageDigest
import java.time.Duration
import java.util.HexFormat
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Release 1.2.0 on a releases page on this machine, its latest.json signed with a key made for the test, listing its
// Windows installer.
@Timeout(60)
class GitHubReleasesTest {
    private val releaseKey = ThrowawayKey()
    private val key = requireNotNull(ReleaseKey.parse(releaseKey.public))
    private val installerBytes = Random(12).nextBytes(INSTALLER_SIZE)
    private val listed = Installer(
        Platform.WINDOWS_X64,
        "https://github.com/example/re-roll/releases/download/kotlin-v1.2.0/$MSI",
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(installerBytes)),
        INSTALLER_SIZE.toLong(),
    )
    private val listing = listingOf("1.2.0")
    private val tampered = listing.decodeToString().replace("1.2.0", "9.0.0").encodeToByteArray()
    private val oldListing = listingOf("1.1.0")
    private val tooLong = listingOf("1.2.0", padding = " ".repeat(LISTING_LIMIT))
    private val page = ReleasePage(
        mapOf(
            "latest.json" to listing,
            "latest.json.sig" to releaseKey.sign(listing),
            "tampered.json" to tampered,
            "tampered.json.sig" to releaseKey.sign(listing),
            "old.json" to oldListing,
            "old.json.sig" to releaseKey.sign(oldListing),
            "unsigned.json" to listing,
            "long.json" to tooLong,
            "long.json.sig" to releaseKey.sign(tooLong),
            MSI to installerBytes,
        ),
    )
    private val releases = releasesAt("/latest/latest.json")

    private fun releasesAt(path: String, idle: Duration = PATIENT) =
        GitHubReleases(page.at(path), key, trusted = { it.host == "127.0.0.1" }, idle = idle)

    private fun listingOf(version: String, padding: String = ""): ByteArray =
        """{"version": "$version", "platforms": {"windows-x86_64": {"url": "${listed.url}", "sha256": "${listed.sha256}",
        |"size": ${listed.size}}}$padding}
        """.trimMargin().encodeToByteArray()

    @AfterTest
    fun closeThePage() = page.close()

    @Test
    fun `the newest release is read through the latest link once the release key is seen to have signed it`() {
        // Given
        val expected = Latest.Found(Version.of("1.2.0"), mapOf(Platform.WINDOWS_X64 to listed))

        // When
        val actual = releases.latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json whose version was changed after it was signed is refused`() {
        // Given
        val expected = Latest.Failed("latest.json isn't signed by the release key")

        // When
        val actual = releasesAt("/latest/tampered.json").latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json with no signature beside it is refused`() {
        // Given
        val expected = Latest.Failed("latest.json.sig couldn't be read: answered 404")

        // When
        val actual = releasesAt("/latest/unsigned.json").latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older release's signed latest json served again is read as that older release and no newer`() {
        // Given
        val expected = Latest.Found(Version.of("1.1.0"), mapOf(Platform.WINDOWS_X64 to listed))

        // When
        val actual = releasesAt("/latest/old.json").latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json longer than any release lists is not read`() {
        // Given
        val expected = Latest.Failed("latest.json couldn't be read: was larger than $LISTING_LIMIT bytes")

        // When
        val actual = releasesAt("/latest/long.json").latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a releases page with no latest json is a failed reading saying what it answered`() {
        // Given
        val expected = Latest.Failed("latest.json couldn't be read: answered 404")

        // When
        val actual = releasesAt("/latest/nothing.json").latest()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a releases page that cannot be reached is a failed reading`() {
        // Given
        // Port 0 is never listened on, so nothing answers there, whatever else runs on the machine.
        val nowhere = URI.create("http://127.0.0.1:0/latest/latest.json")
        val expected = true

        // When
        val actual = GitHubReleases(nowhere, key, { true }).latest().let { it is Latest.Failed && it.said.startsWith(COULD_NOT_READ) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a releases page away from where the releases are is never fetched`() {
        // Given
        val url = URI("http://localhost:${page.at("/").port}/download/latest.json")
        val away = GitHubReleases(url, key, trusted = { it.host == "127.0.0.1" })
        val expected = Latest.Failed("$COULD_NOT_READ$url isn't where the game's releases are")

        // When
        val actual = within { away.latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect away from where the releases are is not followed`() {
        // Given
        val away = "http://localhost:${page.at("/").port}/download/latest.json"
        val expected = Latest.Failed("$COULD_NOT_READ$away isn't where the game's releases are")

        // When
        val actual = within { releasesAt("/away/latest.json").latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that never answers is given up once it has been quiet too long`() {
        // Given
        val expected = true

        // When
        val actual = within { releasesAt("/silent/latest.json", idle = IDLE).latest() }.let { it is Latest.Failed && it.said.startsWith(COULD_NOT_READ) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reading that stalls after its first bytes is given up`() {
        // Given
        val expected = true

        // When
        val actual = within { releasesAt("/stalling/latest.json", idle = IDLE).latest() }.let { it is Latest.Failed && it.said.startsWith(COULD_NOT_READ) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that redirects without end is given up after a few hops`() {
        // Given
        val expected = Latest.Failed("${COULD_NOT_READ}was redirected more than 5 times")

        // When
        val actual = within { releasesAt("/looping/latest.json").latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect to a line that never answers is given up within what is left of the deadline`() {
        // Given
        val expected = true

        // When
        val actual = within(seconds = 3) { releasesAt("/delayed/latest.json", idle = Duration.ofSeconds(2)).latest() }.let { it is Latest.Failed && it.said.startsWith(COULD_NOT_READ) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json that trickles is given up once it has taken too long`() {
        // Given
        val expected = Latest.Failed("${COULD_NOT_READ}took too long")

        // When
        val actual = within { releasesAt("/trickling/latest.json", idle = IDLE).latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json that never ends is refused once it is too long and not read on`() {
        // Given
        val expected = Latest.Failed("${COULD_NOT_READ}was larger than $LISTING_LIMIT bytes")

        // When
        val actual = within { releasesAt("/endless/latest.json").latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reading given up is let go of so the line stops sending`() {
        // Given
        val trickling = releasesAt("/trickling/latest.json", idle = IDLE)
        val expected = true

        // When
        trickling.latest()
        val actual = page.abandoned.await(WITHIN_SECONDS, TimeUnit.SECONDS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a reading whose thread is interrupted stops waiting at once`() {
        // Given
        val patient = releasesAt("/stalling/latest.json", idle = Duration.ofMinutes(5))
        val read = AtomicReference<Latest>()
        val reading = Thread { read.set(patient.latest()) }.apply { start() }
        val stalled = page.stalled.await(WITHIN_SECONDS, TimeUnit.SECONDS)
        val expected = true to true

        // When
        reading.interrupt()
        reading.join(TimeUnit.SECONDS.toMillis(WITHIN_SECONDS))
        val actual = stalled to (read.get() is Latest.Failed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only github and the hosts its downloads redirect to are where the releases are and only over https`() {
        // Given
        val addresses = mapOf(
            "https://github.com/yonatankarp/re-roll/releases/latest/download/latest.json" to true,
            "https://release-assets.githubusercontent.com/github-production-release-asset/1/2" to true,
            "https://objects.githubusercontent.com/github-production-release-asset-2e65be/1/2" to true,
            "http://github.com/yonatankarp/re-roll/releases/latest/download/latest.json" to false,
            "https://github.com.example.org/latest.json" to false,
            "https://example.org/github.com/latest.json" to false,
            "https://gist.githubusercontent.com/latest.json" to false,
        )
        val expected = addresses

        // When
        val actual = addresses.keys.associateWith { onGitHub(URI.create(it)) }

        // Then
        assertEquals(expected, actual)
    }
}

// What a line that goes wrong comes to, waited for no longer than a test may take, so one that hangs fails.
private fun <T> within(seconds: Long = WITHIN_SECONDS, work: () -> T): T = CompletableFuture.supplyAsync(work).get(seconds, TimeUnit.SECONDS)

private const val MSI = "Re-roll-1.2.0-windows-x86_64.msi"
private const val INSTALLER_SIZE = 100_000
private const val LISTING_LIMIT = 64 * 1024
private const val COULD_NOT_READ = "latest.json couldn't be read: "
private const val WITHIN_SECONDS = 20L

// Short, so a line that goes wrong is given up quickly, yet long enough for a busy Windows runner's first request, which once took over 2 seconds.
private val IDLE: Duration = Duration.ofSeconds(5)

// What a line that answers is given: a busy Windows runner once took over 5 seconds to answer, and latest()'s two waits fit in the test's 60.
private val PATIENT: Duration = Duration.ofSeconds(25)
