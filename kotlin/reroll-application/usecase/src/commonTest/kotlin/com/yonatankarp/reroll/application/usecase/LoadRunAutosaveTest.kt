package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.CrampedChest
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// The house from bot-3, saved by the player in the hallway and autosaved past the cellar door a minute later, then
// taken up again: the autosave further on is kept, so playing on from the hallway never writes over it.
class LoadRunAutosaveTest {
    private val keeping = Keeping()
    private val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
    private val pastTheDoor = inTheHallway.answering("0")
    private val autosave = AutosaveService(keeping.chest, StoppedClock(NOON + 1.minutes))
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)
    private val theAutosave = SaveName(HAUNTED_HOUSE, "bot-3-autosave")
    private val theHallway = SaveName(HAUNTED_HOUSE, "hallway")

    init {
        SaveRunService(keeping.chest, StoppedClock(NOON))(inTheHallway, "hallway")
        autosave(pastTheDoor)
    }

    /** The text kept under [name], or none. */
    private fun textUnder(name: SaveName) = when (val read = keeping.chest.read(name)) {
        is SaveStore.Read.Found -> read.text
        SaveStore.Read.Missing, is SaveStore.Read.NotRead -> null
    }

    /** The run kept under [name] and its card, or none. */
    private fun keptUnder(name: SaveName) = textUnder(name)?.let { keeping.saveOf(it) to keeping.chest.cardOf(name) }

    @Test
    fun `taking up an earlier save keeps the runs autosave under the next name with its card`() {
        // Given
        val expected = keptUnder(theAutosave)

        // When
        loadRun(theHallway)
        val actual = keptUnder(SaveName(HAUNTED_HOUSE, "bot-3-2-autosave"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up an earlier save leaves no autosave of the run under its own name`() {
        // Given
        val expected = setOf(theHallway, SaveName(HAUNTED_HOUSE, "bot-3-2-autosave"))

        // When
        loadRun(theHallway)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `playing on from an earlier save leaves the autosave further on as it was`() {
        // Given
        val expected = keeping.saveOf(pastTheDoor)

        // When
        autosave(loadRun(theHallway).session.answering("1"))
        val actual = keptUnder(SaveName(HAUNTED_HOUSE, "bot-3-2-autosave"))?.first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the autosave is kept under the first name of its run no save is kept under`() {
        // Given
        keeping.keep(SaveName(HAUNTED_HOUSE, "bot-3-2-autosave"), keeping.saveOf(inTheHallway))
        val expected = keptUnder(theAutosave)

        // When
        loadRun(theHallway)
        val actual = keptUnder(SaveName(HAUNTED_HOUSE, "bot-3-3-autosave"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up the runs own autosave keeps it where it is`() {
        // Given
        val expected = setOf(theHallway, theAutosave)

        // When
        loadRun(theAutosave)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up a save written as the autosave is keeps the autosave where it is`() {
        // Given
        keeping.chest.write(SaveName(HAUNTED_HOUSE, "cellar"), requireNotNull(textUnder(theAutosave)), aPlayersCard())
        val expected = setOf(theHallway, theAutosave, SaveName(HAUNTED_HOUSE, "cellar"))

        // When
        loadRun(SaveName(HAUNTED_HOUSE, "cellar"))
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave there is no room to keep under another name stays where it is`() {
        // Given
        val expected = keptUnder(theAutosave)

        // When
        LoadRunService(keeping.shelf, CrampedChest(keeping.chest))(theHallway)
        val actual = keptUnder(theAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave kept under another name still says the game kept it`() {
        // Given
        val expected = SaveCard.Kind.Autosave

        // When
        loadRun(theHallway)
        val actual = keeping.chest.cardOf(SaveName(HAUNTED_HOUSE, "bot-3-2-autosave"))?.kind

        // Then
        assertEquals(expected, actual)
    }
}
