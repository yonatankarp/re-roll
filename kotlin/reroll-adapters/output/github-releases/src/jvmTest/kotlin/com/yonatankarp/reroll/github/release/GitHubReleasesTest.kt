package com.yonatankarp.reroll.github.release

import com.yonatankarp.reroll.application.port.input.update.Installer
import com.yonatankarp.reroll.application.port.input.update.Platform
import com.yonatankarp.reroll.application.port.output.Downloaded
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
            "Re-roll-1.2.0-tampered.msi" to installerBytes.copyOf().also { it[0] = (it[0] + 1).toByte() },
            "Re-roll-1.2.0-longer.msi" to installerBytes + byteArrayOf(0),
        ),
    )
    private val installer = listed.copy(url = page.at("/download/$MSI").toString())
    private val releases = releasesAt("/latest/latest.json")
    private val impatient = releasesAt("/latest/latest.json", idle = IDLE, longest = LONGEST)

    private fun releasesAt(path: String, idle: Duration = PATIENT, longest: Duration = PATIENT) =
        GitHubReleases(page.at(path), key, trusted = { it.host == "127.0.0.1" }, idle = idle, longest = longest)

    private fun listingOf(version: String, padding: String = ""): ByteArray =
        """{"version": "$version", "platforms": {"windows-x86_64": {"url": "${listed.url}", "sha256": "${listed.sha256}",
        |"size": ${listed.size}}}$padding}""".trimMargin().encodeToByteArray()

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
    fun `an installer that is the one listed is given with its bytes`() {
        // Given
        val expected = installerBytes.toList()

        // When
        val actual = releases.download(installer).listedBytes()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer whose bytes are not the ones listed is told as tampered`() {
        // Given
        val expected = Downloaded.Tampered

        // When
        val actual = releases.download(installer.copy(url = page.at("/download/Re-roll-1.2.0-tampered.msi").toString()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer longer than its listed size is told as tampered`() {
        // Given
        val expected = Downloaded.Tampered

        // When
        val actual = releases.download(installer.copy(url = page.at("/download/Re-roll-1.2.0-longer.msi").toString()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that is not there is a failed download saying what it answered`() {
        // Given
        val url = page.at("/download/Re-roll-1.3.0-windows-x86_64.msi").toString()
        val expected = Downloaded.Failed("$url couldn't be downloaded: answered 404")

        // When
        val actual = releases.download(installer.copy(url = url))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer url that is no address is a failed download and never an exception`() {
        // Given
        val expected = true

        // When
        val actual = releases.download(installer.copy(url = "https://exa mple.org/a.msi")) is Downloaded.Failed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer away from where the releases are is never fetched`() {
        // Given
        val url = "http://localhost:${page.at("/").port}/download/$MSI"
        val expected = Downloaded.Failed("$url couldn't be downloaded: $url isn't where the game's releases are")

        // When
        val actual = releases.download(installer.copy(url = url))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect away from where the releases are is not followed`() {
        // Given
        val url = page.at("/away/$MSI").toString()
        val away = "http://localhost:${page.at("/").port}/download/$MSI"
        val expected = Downloaded.Failed("$url couldn't be downloaded: $away isn't where the game's releases are")

        // When
        val actual = releases.download(installer.copy(url = url))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that never answers is given up once it has been quiet too long`() {
        // Given
        val url = page.at("/silent/$MSI").toString()
        val expected = true

        // When
        val actual = within { impatient.download(installer.copy(url = url)) }.let { it is Downloaded.Failed && it.said.startsWith("$url couldn't be downloaded: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a download that stalls after its first bytes is given up once it has been quiet too long`() {
        // Given
        val url = page.at("/stalling/$MSI").toString()
        val expected = Downloaded.Failed("$url couldn't be downloaded: stalled")

        // When
        val actual = within { impatient.download(installer.copy(url = url)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a download that trickles on past the longest a download may take is given up`() {
        // Given
        val url = page.at("/trickling/$MSI").toString()
        val expected = Downloaded.Failed("$url couldn't be downloaded: took too long")

        // When
        val actual = within { impatient.download(installer.copy(url = url)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that redirects without end is given up after a few hops`() {
        // Given
        val url = page.at("/looping/$MSI").toString()
        val expected = Downloaded.Failed("$url couldn't be downloaded: was redirected more than 5 times")

        // When
        val actual = within { releases.download(installer.copy(url = url)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a redirect to a line that never answers is given up within what is left of the deadline`() {
        // Given
        val url = page.at("/delayed/$MSI").toString()
        val hasty = releasesAt("/latest/latest.json", idle = Duration.ofSeconds(4), longest = Duration.ofSeconds(2))
        val expected = true

        // When
        val actual = within(seconds = 3) { hasty.download(installer.copy(url = url)) }
            .let { it is Downloaded.Failed && it.said.startsWith("$url couldn't be downloaded: ") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a latest json that trickles is given up within the wait for latest json and not an installer's`() {
        // Given
        val trickling = releasesAt("/trickling/latest.json", idle = IDLE, longest = Duration.ofMinutes(10))
        val expected = Latest.Failed("latest.json couldn't be read: took too long")

        // When
        val actual = within { trickling.latest() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an installer that never ends is refused once it is longer than listed and not read on`() {
        // Given
        val url = page.at("/endless/$MSI").toString()
        val expected = Downloaded.Tampered

        // When
        val actual = within { releases.download(installer.copy(url = url)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a download given up is let go of so the line stops sending`() {
        // Given
        val url = page.at("/trickling/$MSI").toString()
        val expected = true

        // When
        impatient.download(installer.copy(url = url))
        val actual = page.abandoned.await(WITHIN_SECONDS, TimeUnit.SECONDS)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a download whose thread is interrupted stops waiting at once`() {
        // Given
        val url = page.at("/stalling/$MSI").toString()
        val patient = releasesAt("/latest/latest.json", idle = Duration.ofMinutes(5), longest = Duration.ofMinutes(5))
        val downloaded = AtomicReference<Downloaded>()
        val downloading = Thread { downloaded.set(patient.download(installer.copy(url = url))) }.apply { start() }
        val stalled = page.stalled.await(WITHIN_SECONDS, TimeUnit.SECONDS)
        val expected = true to true

        // When
        downloading.interrupt()
        downloading.join(TimeUnit.SECONDS.toMillis(WITHIN_SECONDS))
        val actual = stalled to (downloaded.get() is Downloaded.Failed)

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

// The bytes of a download that was the installer listed; any other is the test's failure.
private fun Downloaded.listedBytes(): List<Byte> = when (this) {
    is Downloaded.Signed -> bytes.toList()
    Downloaded.Tampered, is Downloaded.Failed -> error("Not the one listed: $this")
}

private const val MSI = "Re-roll-1.2.0-windows-x86_64.msi"
private const val INSTALLER_SIZE = 100_000
private const val LISTING_LIMIT = 64 * 1024
private const val COULD_NOT_READ = "latest.json couldn't be read: "
private const val WITHIN_SECONDS = 20L
// Short, so a line that goes wrong is given up quickly, yet long enough for a busy Windows runner's first request, which once took over 2 seconds.
private val IDLE: Duration = Duration.ofSeconds(5)
// What a line that answers is given: a busy Windows runner once took over 5 seconds to answer, and latest()'s two waits fit in the test's 60.
private val PATIENT: Duration = Duration.ofSeconds(25)
private val LONGEST: Duration = Duration.ofSeconds(10)
