package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.InstallLog
import com.yonatankarp.reroll.application.fixtures.Keyring
import com.yonatankarp.reroll.application.fixtures.PACKED
import com.yonatankarp.reroll.application.fixtures.REPACKED
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.StoreLedger
import com.yonatankarp.reroll.application.fixtures.StoreUnpacker
import com.yonatankarp.reroll.application.fixtures.Storefronts
import com.yonatankarp.reroll.application.fixtures.aPackage
import com.yonatankarp.reroll.application.fixtures.aPlugin
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageInstalled
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// A package of the tales' store installed: The Lantern Road, which needs the Road Rules the same store offers.
class InstallPackageTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val rules = aPackage("road-rules", title = "Road Rules", plugins = listOf(aPlugin("road-rules")))
    private val road = aPackage("lantern-road", title = "The Lantern Road", sha256 = REPACKED, plugins = listOf(aPlugin("lantern-road", "road-rules")))
    private val lanternRoad = PackageId.of("lantern-road")

    private val shelves = Storefronts(mapOf(tales to listOf(road, rules)))
    private val installs = InstallLog()
    private val unpacker = StoreUnpacker()
    private val content = Shelf()

    private fun install(
        shelves: Storefronts = this.shelves,
        unpacker: StoreUnpacker = this.unpacker,
        tokens: Keyring = Keyring(),
    ) = InstallPackageService(StoreLedger(listOf(tales)), tokens, shelves, installs, unpacker, content)

    @Test
    fun `a package and the one it needs are installed and told in order`() {
        // Given
        val expected: PackageInstalled = PackageInstalled.Installed(listOf("Road Rules", "The Lantern Road"))

        // When
        val actual = install()(tales, lanternRoad)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each package installed is kept as from its store with the zip installed`() {
        // Given
        val expected = mapOf(
            PackageId.of("road-rules") to InstalledFrom(tales, rules.sha256),
            lanternRoad to InstalledFrom(tales, REPACKED),
        )

        // When
        install()(tales, lanternRoad)
        val actual = installs.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each zip is downloaded with the store's token`() {
        // Given
        val tokens = Keyring(TokenKept.InKeychain, tales to "ghp_secret")
        val expected = listOf<Pair<PackageId, String?>>(PackageId.of("road-rules") to "ghp_secret", lanternRoad to "ghp_secret")

        // When
        install(tokens = tokens)(tales, lanternRoad)
        val actual = shelves.downloads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an update installs the store's newer zip alone, over the plugins already in the game`() {
        // Given
        val installs = InstallLog(mapOf(lanternRoad to InstalledFrom(tales, PACKED)))
        val content = Shelf(emptyList(), emptyMap(), holds = setOf("lantern-road", "road-rules").map(PluginId::of).toSet())
        val expected = listOf("lantern-road") to mapOf(lanternRoad to InstalledFrom(tales, REPACKED))

        // When
        InstallPackageService(StoreLedger(listOf(tales)), Keyring(), shelves, installs, unpacker, content)(tales, lanternRoad)
        val actual = unpacker.installed.toList() to installs.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the content is read afresh once after the packages went in`() {
        // Given
        val expected = 1

        // When
        install()(tales, lanternRoad)
        val actual = content.forgotten

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin no store holds refuses the install before anything is downloaded`() {
        // Given
        val lonely = Storefronts(mapOf(tales to listOf(road)))
        val expected: Pair<PackageInstalled, List<Pair<PackageId, String?>>> =
            PackageInstalled.Refused(emptyList(), "The Lantern Road needs road-rules, which none of your stores has.") to emptyList()

        // When
        val actual = install(shelves = lonely)(tales, lanternRoad) to lonely.downloads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package that fails to download stops there and those before it stay installed`() {
        // Given
        val failing = Storefronts(mapOf(tales to listOf(road, rules)), failing = setOf(lanternRoad))
        val expected: Pair<PackageInstalled, List<PackageId>> =
            PackageInstalled.Refused(listOf("Road Rules"), "The Lantern Road didn't download.") to listOf(PackageId.of("road-rules"))

        // When
        val actual = install(shelves = failing)(tales, lanternRoad) to installs.kept.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip the installer refuses is told as it said and nothing after it is installed`() {
        // Given
        val refusing = StoreUnpacker(refused = setOf("road-rules"))
        val expected: Pair<PackageInstalled, List<String>> = PackageInstalled.Refused(emptyList(), "road-rules's zip holds no plugin.") to emptyList()

        // When
        val actual = install(unpacker = refusing)(tales, lanternRoad) to refusing.installed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing installed leaves the content as it was read`() {
        // Given
        val refusing = StoreUnpacker(refused = setOf("road-rules"))
        val expected = 0

        // When
        install(unpacker = refusing)(tales, lanternRoad)
        val actual = content.forgotten

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package the store no longer lists is refused`() {
        // Given
        val expected: PackageInstalled = PackageInstalled.Refused(emptyList(), "That package isn't in oldroad-press/tales any more.")

        // When
        val actual = install()(tales, PackageId.of("old-tale"))

        // Then
        assertEquals(expected, actual)
    }
}
