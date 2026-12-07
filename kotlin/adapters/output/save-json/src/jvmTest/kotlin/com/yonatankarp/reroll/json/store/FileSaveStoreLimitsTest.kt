package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.json.fixtures.THE_RING
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals

// What saves kept as files cannot keep: a name whose file name passes 255 bytes, `.json` and all, where a lower case
// letter takes one byte and a capital three; and a save that a link leads out of them.
class FileSaveStoreLimitsTest {
    private val root: Path = Files.createTempDirectory("saves").toRealPath()
    private val saves = FileSaveStore(root)

    private fun slot(name: String) = SaveName(THE_RING, name)

    @Test
    fun `a name as long as a file name can hold is kept`() {
        // Given
        val names = listOf("a".repeat(250), "A".repeat(83) + "a")
        val expected = names.map { Saved.Kept }

        // When
        val actual = names.map { saves.write(slot(it), SavedText("saved")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name one byte longer than a file name can hold is not kept`() {
        // Given
        val names = listOf("a".repeat(251), "A".repeat(84), "é".repeat(42))
        val expected = names.map { Saved.NameTooLong }

        // When
        val actual = names.map { saves.write(slot(it), SavedText("saved")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is read under a name too long to be kept`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"))
        val expected = SaveStore.Read.Missing

        // When
        val actual = saves.read(slot("A".repeat(84)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that a link leads out of the saves is not read`() {
        // Given
        val secret = Files.createTempDirectory("elsewhere").toRealPath().resolve("secret.json").also { it.writeText("secret") }
        root.resolve("the-ring").createDirectories().resolve("slot.json").createSymbolicLinkPointingTo(secret)
        val expected = SaveStore.Read.NotRead("${root.resolve("the-ring/slot.json")} leads out of $root")

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that a link leads to inside the saves is read`() {
        // Given
        val expected = SaveStore.Read.Found(SavedText("saved"))
        saves.write(slot("kept"), expected.text)
        root.resolve("the-ring/slot.json").createSymbolicLinkPointingTo(root.resolve("the-ring/kept.json"))

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }
}
