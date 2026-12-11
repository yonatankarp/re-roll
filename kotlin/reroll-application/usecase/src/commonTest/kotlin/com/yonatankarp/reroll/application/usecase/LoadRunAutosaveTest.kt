package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.ChestWithABadPlace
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
// taken up again: the autosave further on is kept as the run's earlier one, so playing on from the hallway never
// writes over it; and taking up that earlier one again swaps the two, so playing on from it never writes over the
// other.
class LoadRunAutosaveTest {
    private val keeping = Keeping()
    private val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
    private val pastTheDoor = inTheHallway.answering("0")
    private val autosave = AutosaveService(keeping.chest, StoppedClock(NOON + 1.minutes))
    private val loadRun = LoadRunService(keeping.shelf, keeping.chest)
    private val theAutosave = SaveName(HAUNTED_HOUSE, "bot-3-autosave")
    private val theHallway = SaveName(HAUNTED_HOUSE, "hallway")
    private val theEarlierAutosave = SaveName(HAUNTED_HOUSE, "bot-3-earlier-autosave")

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
    fun `taking up an earlier save keeps the runs autosave as its earlier one with its card`() {
        // Given
        val expected = keptUnder(theAutosave)

        // When
        loadRun(theHallway)
        val actual = keptUnder(theEarlierAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up an earlier save leaves the runs own autosave where it is`() {
        // Given
        val expected = keptUnder(theAutosave)

        // When
        loadRun(theHallway)
        val actual = keptUnder(theAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `playing on from an earlier save leaves the autosave further on as it was`() {
        // Given
        val expected = keeping.saveOf(pastTheDoor)

        // When
        autosave(loadRun(theHallway).session.answering("1"))
        val actual = keptUnder(theEarlierAutosave)?.first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up a save again and again keeps only the newest autosave a load would write over`() {
        // Given
        val upstairs = loadRun(theHallway).session.answering("1")
        autosave(upstairs)
        val expected = setOf(theHallway, theAutosave, theEarlierAutosave) to keeping.saveOf(upstairs)

        // When
        autosave(loadRun(theHallway).session.answering("0"))
        val actual = keeping.chest.names to keptUnder(theEarlierAutosave)?.first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave already kept as the earlier one is not written again`() {
        // Given
        loadRun(theHallway)
        val expected = keeping.chest.written

        // When
        loadRun(theHallway)
        val actual = keeping.chest.written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up the earlier autosave makes it the runs own and keeps the own one aside with their cards`() {
        // Given
        val upstairs = loadRun(theHallway).session.answering("1")
        autosave(upstairs)
        val expected = keptUnder(theEarlierAutosave) to keptUnder(theAutosave)

        // When
        loadRun(theEarlierAutosave)
        val actual = keptUnder(theAutosave) to keptUnder(theEarlierAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `playing on from the earlier autosave leaves the run played on from the hallway as it was`() {
        // Given
        val upstairs = loadRun(theHallway).session.answering("1")
        autosave(upstairs)
        val expected = keeping.saveOf(upstairs)

        // When
        autosave(loadRun(theEarlierAutosave).session.answering("0"))
        val actual = keptUnder(theEarlierAutosave)?.first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up the earlier autosave where the runs own cannot be put aside leaves both where they are`() {
        // Given
        val upstairs = loadRun(theHallway).session.answering("1")
        autosave(upstairs)
        val expected = keptUnder(theAutosave) to keptUnder(theEarlierAutosave)

        // When
        LoadRunService(keeping.shelf, ChestWithABadPlace(keeping.chest, theEarlierAutosave))(theEarlierAutosave)
        val actual = keptUnder(theAutosave) to keptUnder(theEarlierAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up the runs own autosave keeps nothing more`() {
        // Given
        val expected = setOf(theHallway, theAutosave)

        // When
        loadRun(theAutosave)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `taking up a save written as the autosave is keeps nothing more`() {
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
    fun `an autosave there is no room to keep again stays where it is`() {
        // Given
        val expected = setOf(theHallway, theAutosave) to keptUnder(theAutosave)

        // When
        LoadRunService(keeping.shelf, CrampedChest(keeping.chest))(theHallway)
        val actual = keeping.chest.names to keptUnder(theAutosave)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an earlier autosave still says the game kept it`() {
        // Given
        val expected = SaveCard.Kind.Autosave

        // When
        loadRun(theHallway)
        val actual = keeping.chest.cardOf(theEarlierAutosave)?.kind

        // Then
        assertEquals(expected, actual)
    }
}
