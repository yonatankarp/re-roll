package com.yonatankarp.reroll.json.store

import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.json.fixtures.A_PLAYERS_CARD
import com.yonatankarp.reroll.json.fixtures.NOON
import com.yonatankarp.reroll.json.fixtures.THE_RING
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.deleteExisting
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

// Saves kept as files when the disk refuses one of the steps: a folder full of things stands where a save or its card
// would be written or thrown away, so that step fails and the others do not.
class FileSaveStoreFaultsTest {
    private val root: Path = Files.createTempDirectory("saves").toRealPath()
    private val saves = FileSaveStore(root)
    private val autosaved = SaveCard(SaveCard.Kind.Autosave, NOON + 1.hours, "The Ring", null, "Ash · 2 Luck", false)

    private fun slot(name: String) = SaveName(THE_RING, name)

    /** The card kept beside the save in the slot named [name], as its file reads. */
    private fun cardIn(name: String): SaveCard? = SaveCards.read(root.resolve("the-ring/$name.card").readText())

    @Test
    fun `a save that cannot take its place leaves the card of the save before it as it was`() {
        // Given
        saves.write(slot("slot"), SavedText("earlier"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.json").deleteExisting()
        root.resolve("the-ring/slot.json/kept").createDirectories()
        val expected = Pair(true, A_PLAYERS_CARD)

        // When
        val notKept = saves.write(slot("slot"), SavedText("later"), autosaved) is Saved.NotKept
        val actual = Pair(notKept, cardIn("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be written is kept all the same and read as written`() {
        // Given
        root.resolve("the-ring/slot.card/kept").createDirectories()
        val expected = Pair(Saved.Kept, SaveStore.Read.Found(SavedText("saved")))

        // When
        val actual = Pair(saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD), saves.read(slot("slot")))

        // Then
        assertEquals(expected, actual)
    }

    // Why is the file system's to say.
    @Test
    fun `a save that cannot be thrown away is not deleted and keeps its card`() {
        // Given
        root.resolve("the-ring/slot.json/kept").createDirectories()
        root.resolve("the-ring/slot.card").writeText(SaveCards.write(A_PLAYERS_CARD))
        val expected = Pair(true, A_PLAYERS_CARD)

        // When
        val notDeleted = saves.delete(slot("slot")) is Deleted.NotDeleted
        val actual = Pair(notDeleted, cardIn("slot"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be thrown away is gone all the same`() {
        // Given
        saves.write(slot("slot"), SavedText("saved"), A_PLAYERS_CARD)
        root.resolve("the-ring/slot.card").deleteExisting()
        root.resolve("the-ring/slot.card/kept").createDirectories()
        val expected = Triple(Deleted.Gone, SaveStore.Read.Missing, emptyList<SaveStore.Listed>())

        // When
        val actual = Triple(saves.delete(slot("slot")), saves.read(slot("slot")), saves.list())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a card left behind by a save thrown away is replaced by the next save under its name`() {
        // Given
        root.resolve("the-ring/slot.card").also { it.parent.createDirectories() }.writeText(SaveCards.write(A_PLAYERS_CARD))
        val expected = listOf(SaveStore.Listed.Carded(slot("slot"), autosaved))

        // When
        saves.write(slot("slot"), SavedText("saved"), autosaved)
        val actual = saves.list()

        // Then
        assertEquals(expected, actual)
    }
}
