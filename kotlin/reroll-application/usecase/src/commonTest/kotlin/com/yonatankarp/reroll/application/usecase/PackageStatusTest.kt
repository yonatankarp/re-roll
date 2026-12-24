package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.InstallLog
import com.yonatankarp.reroll.application.fixtures.Keyring
import com.yonatankarp.reroll.application.fixtures.PACKED
import com.yonatankarp.reroll.application.fixtures.REPACKED
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.StoreLedger
import com.yonatankarp.reroll.application.fixtures.Storefronts
import com.yonatankarp.reroll.application.fixtures.aPackage
import com.yonatankarp.reroll.application.fixtures.aPlugin
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whether each package the tales' store offers is in the game: by what was kept of installing it, and the plugins the
// game holds.
class PackageStatusTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")
    private val lanternRoad = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road")))
    private val roadRules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
    private val hollowmereArt = aPackage("hollowmere-art")

    // The status the tales' store lists [pkg] with, as [installs] and the game's plugins [holds] have it.
    private fun statusOf(pkg: IndexedPackage, installs: InstallLog = InstallLog(), vararg holds: String): PackageStatus? {
        val shelves = Storefronts(mapOf(tales to listOf(pkg)))
        val content = Shelf(emptyList(), emptyMap(), holds = holds.map(PluginId::of).toSet())
        val listed = ListStoresService(StoreLedger(listOf(tales)), Keyring(), shelves, installs, content)().single().offer
        return (listed as? StoreOffer.Read)?.packages?.single()?.status
    }

    private fun installedFrom(pkg: String, repo: StoreRepo, sha256: String) = InstallLog(mapOf(PackageId.of(pkg) to InstalledFrom(repo, sha256)))

    @Test
    fun `a package installed from this store whose zip is the one it lists is installed`() {
        // Given
        val installs = installedFrom("lantern-road", tales, PACKED)
        val expected = PackageStatus.Installed

        // When
        val actual = statusOf(lanternRoad, installs, "lantern-road")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed from this store which has packed a new zip of it since is an update`() {
        // Given
        val installs = installedFrom("lantern-road", tales, REPACKED)
        val expected = PackageStatus.Update

        // When
        val actual = statusOf(lanternRoad, installs, "lantern-road")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package never installed whose plugins the game lacks is to install`() {
        // Given
        val expected = PackageStatus.Install

        // When
        val actual = statusOf(lanternRoad)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package never installed from a store whose plugins are all in the game is installed`() {
        // Given
        val expected = PackageStatus.Installed

        // When
        val actual = statusOf(roadRules, InstallLog(), "road-rules", "lantern-road")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed from this store whose plugins are gone from the game is to install again`() {
        // Given
        val installs = installedFrom("lantern-road", tales, PACKED)
        val expected = PackageStatus.Install

        // When
        val actual = statusOf(lanternRoad, installs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package of no plugins installed from this store is told by what was kept of it`() {
        // Given
        val installs = installedFrom("hollowmere-art", tales, REPACKED)
        val expected = PackageStatus.Update

        // When
        val actual = statusOf(hollowmereArt, installs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package of no plugins never installed is to install`() {
        // Given
        val expected = PackageStatus.Install

        // When
        val actual = statusOf(hollowmereArt)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed from another store offers no update from this one`() {
        // Given
        val installs = installedFrom("lantern-road", maps, REPACKED)
        val expected = PackageStatus.Installed

        // When
        val actual = statusOf(lanternRoad, installs, "lantern-road")

        // Then
        assertEquals(expected, actual)
    }
}
