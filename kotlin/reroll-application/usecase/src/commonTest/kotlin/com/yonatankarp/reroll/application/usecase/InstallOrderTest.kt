package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.InstallLog
import com.yonatankarp.reroll.application.fixtures.Keyring
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.StoreLedger
import com.yonatankarp.reroll.application.fixtures.StoreUnpacker
import com.yonatankarp.reroll.application.fixtures.Storefronts
import com.yonatankarp.reroll.application.fixtures.aPackage
import com.yonatankarp.reroll.application.fixtures.aPlugin
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.IndexedPackage
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// The order a package of the tales' store is installed in, after the packages that give it the plugins it needs.
class InstallOrderTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")

    // The packages installed, in order, for [wanted] of the tales' store, from [stocked] stores, the game holding [holds].
    private fun installedFor(wanted: String, stocked: Map<StoreRepo, List<IndexedPackage>>, vararg holds: String): List<String> {
        val unpacker = StoreUnpacker()
        val content = Shelf(emptyList(), emptyMap(), holds = holds.map(PluginId::of).toSet())
        val install = InstallPackageService(StoreLedger(stocked.keys.toList()), Keyring(), Storefronts(stocked), InstallLog(), unpacker, content)
        install(tales, PackageId.of(wanted))
        return unpacker.installed
    }

    @Test
    fun `a package needing a plugin its own store holds is installed after the package holding it`() {
        // Given
        val rules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules")))
        val expected = listOf("road-rules", "lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(road, rules)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin its own store lacks comes from another store`() {
        // Given
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "hollowmere-maps")))
        val hollowmere = aPackage("hollowmere", plugins = listOf(aPlugin("hollowmere-maps")))
        val expected = listOf("hollowmere", "lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(road), maps to listOf(hollowmere)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin both stores hold comes from the package's own store`() {
        // Given
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules")))
        val ownRules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
        val otherRules = aPackage("guild-rules", plugins = listOf(aPlugin("road-rules")))
        val expected = listOf("road-rules", "lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(maps to listOf(otherRules), tales to listOf(road, ownRules)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the game holds already is not installed again`() {
        // Given
        val rules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules")))
        val expected = listOf("lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(road, rules)), "road-rules")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the package holds itself is not looked for elsewhere`() {
        // Given
        val rules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules"), aPlugin("road-rules")))
        val expected = listOf("lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(rules, road)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package two others need is installed once before both`() {
        // Given
        val rules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules")))
        val maps = aPackage("road-maps", plugins = listOf(aPlugin("road-maps", "road-rules")))
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules", "road-maps")))
        val expected = listOf("road-rules", "road-maps", "lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(road, maps, rules)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `packages that need each other are each installed once`() {
        // Given
        val road = aPackage("lantern-road", plugins = listOf(aPlugin("lantern-road", "road-rules")))
        val rules = aPackage("road-rules", plugins = listOf(aPlugin("road-rules", "lantern-road")))
        val expected = listOf("road-rules", "lantern-road")

        // When
        val actual = installedFor("lantern-road", mapOf(tales to listOf(road, rules)))

        // Then
        assertEquals(expected, actual)
    }
}
