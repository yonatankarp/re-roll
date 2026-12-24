package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import java.nio.file.Files
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// The player's stores kept in a file between games.
class StoreListFileTest {
    private val folder = createTempDirectory("stores")
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")

    @Test
    fun `the stores kept are read back in a later game in their order`() {
        // Given
        val file = folder.resolve("game/stores")
        StoreListFile(file).keep(listOf(tales, maps))
        val expected = listOf(tales, maps)

        // When
        val actual = StoreListFile(file).repos()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no file kept there are no stores`() {
        // Given
        val expected = emptyList<StoreRepo>()

        // When
        val actual = StoreListFile(folder.resolve("stores")).repos()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line naming no store is passed over`() {
        // Given
        val file = folder.resolve("stores").apply { writeText("oldroad-press/tales\nnot a store\n\nlantern-guild/maps\n") }
        val expected = listOf(tales, maps)

        // When
        val actual = StoreListFile(file).repos()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is left beside the file once it is written`() {
        // Given
        StoreListFile(folder.resolve("stores")).keep(listOf(tales))
        val expected = listOf("stores")

        // When
        val actual = Files.list(folder).use { files -> files.map { it.fileName.toString() }.toList() }

        // Then
        assertEquals(expected, actual)
    }
}
