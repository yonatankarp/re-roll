package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.json.fixtures.A_PLAYERS_CARD
import com.yonatankarp.reroll.json.fixtures.NOON
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.kernel.plugin.PluginId
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.createSymbolicLinkPointingTo
import kotlin.io.path.deleteExisting
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

// Saves kept as files listed with their cards, and thrown away, in a folder of their own, a test's alone.
class FileSaveStoreListTest {
    private val root: Path = Files.createTempDirectory("saves").toRealPath()
    private val saves = FileSaveStore(root)
    private val theStreet = PluginId.of("the-street")
    private val autosaved = SaveCard(SaveCard.Kind.Autosave, NOON + 1.hours, "The Ring", null, "Ash · 2 Luck", false)

    private fun slot(name: String) = SaveName(THE_RING, name)

    @Test
    fun `nothing is listed before anything is saved`() {
        // Given
        val expected = emptyList<SaveStore.Listed>()

        // When
        val actual = FileSaveStore(root.resolve("never made")).list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every save is listed with the card it was written with`() {
        // Given
        val expected = setOf(
            SaveStore.Listed.Carded(slot("Slot 1/ü"), A_PLAYERS_CARD),
            SaveStore.Listed.Carded(SaveName(theStreet, "autosave"), autosaved),
        )

        // When
        saves.write(slot("Slot 1/ü"), SavedText("saved"), A_PLAYERS_CARD)
        saves.write(SaveName(theStreet, "autosave"), SavedText("saved"), autosaved)
        val actual = saves.list().toSet()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save written again is listed once with its later card`() {
        // Given
        val expected = listOf(SaveStore.Listed.Carded(slot("slot"), autosaved))

        // When
        saves.write(slot("slot"), SavedText("earlier"), A_PLAYERS_CARD)
        saves.write(slot("slot"), SavedText("later"), autosaved)
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card is missing is listed with none`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.card").deleteExisting()
        val expected = listOf(SaveStore.Listed.Bare(slot("slot")))

        // When
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read is listed as unreadable`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.card").writeText("{\"kind\":")
        val expected = listOf(SaveStore.Listed.Unreadable(slot("slot"), "slot.card is not a save's card"))

        // When
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card was replaced by a folder is listed as unreadable`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.card").deleteExisting()
        root.resolve("the-ring/slot.card").createDirectories()
        val expected = true

        // When
        val actual = saves.list().single() is SaveStore.Listed.Unreadable

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `files this store would not have written are not listed`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/.slot123.tmp").writeText("half written")
        root.resolve("the-ring/Upper.json").writeText("named by hand")
        root.resolve("the-ring/a%2Fb.json").writeText("hex in upper case")
        root.resolve("the-ring/%zz.json").writeText("not hex")
        root.resolve("the-ring/%ff.json").writeText("not UTF-8")
        root.resolve("the-ring/notes.txt").writeText("a note")
        root.resolve("the-ring/folder.json").createDirectories()
        root.resolve("Not An Adventure").createDirectories().resolve("slot.json").writeText("saved")
        root.resolve("stray.json").writeText("saved")
        val expected = listOf(SaveStore.Listed.Carded(slot("slot"), A_PLAYERS_CARD))

        // When
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventures folder that a link leads out of the saves is not listed`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath()
        FileSaveStore(elsewhere).write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring").createSymbolicLinkPointingTo(elsewhere.resolve("the-ring"))
        val expected = emptyList<SaveStore.Listed>()

        // When
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card that a link leads out of the saves is not read`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath().resolve("slot.card")
        elsewhere.writeText(SaveCards.write(A_PLAYERS_CARD))
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.card").deleteExisting()
        root.resolve("the-ring/slot.card").createSymbolicLinkPointingTo(elsewhere)
        val expected = listOf(SaveStore.Listed.Unreadable(slot("slot"), "${root.resolve("the-ring/slot.card")} leads out of $root"))

        // When
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save thrown away is neither listed nor read nor left with its card`() {
        // Given
        saves.write(slot("gone"), SavedText("saved"), A_PLAYERS_CARD)
        saves.write(slot("kept"), SavedText("saved"), A_PLAYERS_CARD)
        val expected = Triple(listOf(SaveStore.Listed.Carded(slot("kept"), A_PLAYERS_CARD)), SaveStore.Read.Missing, listOf("kept.card", "kept.json"))

        // When
        saves.delete(slot("gone"))
        val actual = Triple(saves.list(), saves.read(slot("gone")), root.resolve("the-ring").listDirectoryEntries().map { it.name }.sorted())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `throwing away a save that is not there is told as gone`() {
        // Given
        val expected = listOf(Deleted.Gone, Deleted.Gone, Deleted.Gone)

        // When
        saves.write(slot("kept"), SavedText("saved"), A_PLAYERS_CARD)
        val actual = listOf(slot("never"), SaveName(theStreet, "never"), slot("x".repeat(300))).map { saves.delete(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save in an adventures folder that a link leads out of the saves is not thrown away`() {
        // Given
        val elsewhere = Files.createTempDirectory("elsewhere").toRealPath()
        FileSaveStore(elsewhere).write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring").createSymbolicLinkPointingTo(elsewhere.resolve("the-ring"))
        val expected = Pair(Deleted.NotDeleted("${root.resolve("the-ring")} leads out of $root"), listOf("slot.card", "slot.json"))

        // When
        val actual = Pair(saves.delete(slot("slot")), elsewhere.resolve("the-ring").listDirectoryEntries().map { it.name }.sorted())

        // Then
        assertEquals(expected, actual)
    }

    // A folder full of things stands where the save is, so it cannot be thrown away; why is the file system's to say.
    @Test
    fun `a save that cannot be thrown away is not deleted`() {
        // Given
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = true

        // When
        val actual = saves.delete(slot("slot")) is Deleted.NotDeleted

        // Then
        assertEquals(expected, actual)
    }

    // A folder full of things stands where the save was, so the save cannot be moved into its place.
    @Test
    fun `a save that cannot take its place leaves no card of the save before it`() {
        // Given
        saves.write(slot("slot"), SavedText("earlier"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.json").deleteExisting()
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = listOf("slot.json")

        // When
        saves.write(slot("slot"), SavedText("later"), autosaved)
        val actual = root.resolve("the-ring").listDirectoryEntries().map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
