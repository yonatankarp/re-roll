package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.json.fixtures.A_PLAYERS_CARD
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.test.Test
import kotlin.test.assertEquals

// Saves kept as files in a folder of their own, a test's alone.
class FileSaveStoreTest {
    private val root: Path = Files.createTempDirectory("saves").toRealPath()
    private val saves = FileSaveStore(root)

    private fun slot(name: String) = SaveName(THE_RING, name)

    @Test
    fun `a save written is read back as the text it was written as`() {
        // Given
        val text = SavedText("{\"seed\":\"Ünder the ring ☂\"}")
        val expected = SaveStore.Read.Found(text)

        // When
        saves.write(slot("slot 1"), text, A_PLAYERS_CARD)
        val actual = saves.read(slot("slot 1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is read under a name nothing was saved under`() {
        // Given
        saves.write(slot("kept"), SavedText("kept"), A_PLAYERS_CARD)
        val names = listOf(SaveName(PluginId.of("the-street"), "kept"), slot("other"))
        val expected = listOf(SaveStore.Read.Missing, SaveStore.Read.Missing)

        // When
        val actual = names.map { saves.read(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save written again under its name replaces the one kept there`() {
        // Given
        val expected = SaveStore.Read.Found(SavedText("later"))

        // When
        saves.write(slot("slot"), SavedText("earlier"), A_PLAYERS_CARD)
        saves.write(slot("slot"), expected.text, A_PLAYERS_CARD)
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `names that differ in case or in characters a file name cannot hold are kept apart`() {
        // Given
        val names = listOf("Slot", "slot", "a/b", "a%2fb", "a%2Fb", "..", "", ".json", "ü", "u")
        val expected = names.map { SaveStore.Read.Found(SavedText("saved as $it")) }

        // When
        names.forEach { saves.write(slot(it), SavedText("saved as $it"), A_PLAYERS_CARD) }
        val actual = names.map { saves.read(slot(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save is kept in its adventures folder named in lower case letters digits dashes and underscores`() {
        // Given
        val names = listOf("slot-1_b", "Slot 1", "Ünder/", "..", "\tslot")
        val expected = listOf("slot-1_b.json", "%53lot%201.json", "%c3%9cnder%2f.json", "%2e%2e.json", "%09slot.json")

        // When
        val actual = names.map { name ->
            saves.write(slot(name), SavedText(name), A_PLAYERS_CARD)
            root.resolve("the-ring").listDirectoryEntries().single { Files.readString(it) == name }.name
        }

        // Then
        assertEquals(expected, actual)
    }

    // Windows hands a file named for a device, whatever its extension, to the device: a save written there is lost.
    @Test
    fun `a save named as windows names a device is kept in a file named otherwise`() {
        // Given
        val names = listOf("con", "prn", "aux", "nul", "com0", "com1", "lpt0", "lpt9", "com", "nul-1", "conx")
        val expected = listOf(
            "%63on.json", "%70rn.json", "%61ux.json", "%6eul.json", "%63om0.json", "%63om1.json", "%6cpt0.json",
            "%6cpt9.json", "com.json", "nul-1.json", "conx.json",
        )

        // When
        val actual = names.map { name ->
            saves.write(slot(name), SavedText(name), A_PLAYERS_CARD)
            root.resolve("the-ring").listDirectoryEntries("*.json").single { Files.readString(it) == name }.name
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save named as windows names a device is read and listed under its name`() {
        // Given
        val names = listOf("con", "nul", "com1")
        val expected = names.map { SaveStore.Read.Found(SavedText("saved as $it")) } to names.map { slot(it) }.toSet()

        // When
        names.forEach { saves.write(slot(it), SavedText("saved as $it"), A_PLAYERS_CARD) }
        val actual = names.map { saves.read(slot(it)) } to saves.list().map { it.name }.toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing but its card is left beside a save once it is written`() {
        // Given
        val expected = listOf("slot.card", "slot.json")

        // When
        saves.write(slot("slot"), SavedText("earlier"), A_PLAYERS_CARD)
        saves.write(slot("slot"), SavedText("later"), A_PLAYERS_CARD)
        val actual = root.resolve("the-ring").listDirectoryEntries().map { it.name }.sorted()

        // Then
        assertEquals(expected, actual)
    }

    // A folder stands where the save would go, so the save cannot be moved into its place.
    @Test
    fun `a save that cannot take its place leaves nothing written beside it`() {
        // Given
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = listOf("slot.json")

        // When
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        val actual = root.resolve("the-ring").listDirectoryEntries().map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    // Why is the file system's to say, in its own words.
    @Test
    fun `a save that cannot take its place is not kept`() {
        // Given
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = true

        // When
        val actual = saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD) is Saved.NotKept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventures folder that a link leads out of the saves is not written`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath()
        root.resolve("the-ring").createSymbolicLinkPointingTo(elsewhere)
        val expected = Saved.NotKept("${root.resolve("the-ring")} leads out of $root")

        // When
        val actual = saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventures folder that a link leads out of the saves is not read`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath()
        root.resolve("the-ring").createSymbolicLinkPointingTo(elsewhere)
        val expected = SaveStore.Read.NotRead("${root.resolve("the-ring")} leads out of $root")

        // When
        val actual = saves.read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save is read from its adventures folder when the saves are reached through a link`() {
        // Given
        val linked = Files.createTempDirectory("linked").resolve("saves").createSymbolicLinkPointingTo(root)
        root.resolve("the-ring").createDirectories()
        val expected = SaveStore.Read.Found(SavedText("saved"))

        // When
        FileSaveStore(linked).write(slot("slot"), expected.text, A_PLAYERS_CARD)
        val actual = FileSaveStore(linked).read(slot("slot"))

        // Then
        assertEquals(expected, actual)
    }

    // Why is the file system's to say, in its own words.
    @Test
    fun `a save where a folder stands is not read`() {
        // Given
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = true

        // When
        val actual = saves.read(slot("slot")) is SaveStore.Read.NotRead

        // Then
        assertEquals(expected, actual)
    }
}
