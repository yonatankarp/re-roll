package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Drawer
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.Unpacker
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import kotlin.test.Test
import kotlin.test.assertEquals

// The player picks a zip of adventures to put in their content folder, from a shelf with no adventure yet.
class InstallZipTest {
    @Test
    fun `the zip the player picks is handed to the installer`() {
        // Given
        val installer = Unpacker()
        val expected = listOf("the tale's zip")

        // When
        InstallZipService(Drawer("the tale's zip"), installer, Shelf())()
        val actual = installer.handed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no zip picked installs nothing and says so`() {
        // Given
        val installer = Unpacker()
        val expected: Pair<ZipInstalled, List<String>> = ZipInstalled.NonePicked to emptyList()

        // When
        val actual = InstallZipService(Drawer(picked = null), installer, Shelf())() to installer.handed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip installed is told and the content read so far is let go of`() {
        // Given
        val content = Shelf()
        val expected: Pair<ZipInstalled, Int> = ZipInstalled.Installed(listOf("tale")) to 1

        // When
        val actual = InstallZipService(Drawer("the tale's zip"), Unpacker(), content)() to content.forgotten

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip refused is told and the content read so far is kept`() {
        // Given
        val content = Shelf()
        val refused = ZipInstalled.Refused("The zip is empty.")
        val expected: Pair<ZipInstalled, Int> = refused to 0

        // When
        val actual = InstallZipService(Drawer("an empty zip"), Unpacker(refused), content)() to content.forgotten

        // Then
        assertEquals(expected, actual)
    }
}
