package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.output.InstalledFrom
import java.io.IOException
import kotlin.io.path.createDirectories
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// What was installed from the stores, kept in a file between games.
class StoreInstallsFileTest {
    private val folder = createTempDirectory("installs")
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")
    private val road = PackageId.of("lantern-road")
    private val atlas = PackageId.of("hollowmere-atlas")
    private val packed = "a".repeat(64)
    private val repacked = "b".repeat(64)

    @Test
    fun `each package installed is read back in a later game with its store and zip`() {
        // Given
        val file = folder.resolve("game/store-installs")
        StoreInstallsFile(file).keep(road, tales, packed)
        StoreInstallsFile(file).keep(atlas, maps, repacked)
        val expected = mapOf(road to InstalledFrom(tales, packed), atlas to InstalledFrom(maps, repacked))

        // When
        val actual = StoreInstallsFile(file).installed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed again keeps only its latest install`() {
        // Given
        val file = folder.resolve("store-installs")
        StoreInstallsFile(file).keep(road, tales, packed)
        StoreInstallsFile(file).keep(road, maps, repacked)
        val expected = mapOf(road to InstalledFrom(maps, repacked))

        // When
        val actual = StoreInstallsFile(file).installed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no file kept nothing was installed`() {
        // Given
        val expected = emptyMap<PackageId, InstalledFrom>()

        // When
        val actual = StoreInstallsFile(folder.resolve("store-installs")).installed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line that cannot be read is passed over`() {
        // Given
        val file = folder.resolve("store-installs").apply {
            writeText("lantern-road oldroad-press/tales $packed\nNot A Package oldroad-press/tales $packed\nhollowmere-atlas $repacked\n\n")
        }
        val expected = mapOf(road to InstalledFrom(tales, packed))

        // When
        val actual = StoreInstallsFile(file).installed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a write that fails partway leaves the file kept before it whole`() {
        // Given
        val file = folder.resolve("store-installs")
        StoreInstallsFile(file).keep(road, tales, packed)
        folder.resolve("store-installs.writing/held").createDirectories()
        val expected = mapOf(road to InstalledFrom(tales, packed))

        // When
        assertFailsWith<IOException> { StoreInstallsFile(file).keep(atlas, maps, repacked) }
        val actual = StoreInstallsFile(file).installed()

        // Then
        assertEquals(expected, actual)
    }
}
