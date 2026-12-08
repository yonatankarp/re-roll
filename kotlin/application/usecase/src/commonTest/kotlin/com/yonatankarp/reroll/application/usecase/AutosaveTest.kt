package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.run.log.Save
import kotlin.test.Test
import kotlin.test.assertEquals

// The game keeping each adventure's run after every answer: the haunted house from bot-3 and the goblin ambush from
// bot-4.
class AutosaveTest {
    private val keeping = Keeping()
    private val autosave = AutosaveService(keeping.chest, StoppedClock())
    private val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")

    /** The run kept under [name], as its format reads it again. */
    private fun runUnder(name: SaveName): Save<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>? =
        when (val read = keeping.chest.read(name)) {
            is SaveStore.Read.Found -> keeping.saveOf(read.text)
            SaveStore.Read.Missing, is SaveStore.Read.NotRead -> null
        }

    @Test
    fun `a run is kept under its adventures autosave`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, AutosaveService.AUTOSAVE))

        // When
        autosave(inTheHallway)
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the run kept after the next answer takes the place of the one before`() {
        // Given
        val pastTheDoor = inTheHallway.answering("0")
        autosave(inTheHallway)
        val expected = keeping.saveOf(pastTheDoor)

        // When
        autosave(pastTheDoor)
        val actual = runUnder(SaveName(HAUNTED_HOUSE, AutosaveService.AUTOSAVE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each adventure keeps its own autosave`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, AutosaveService.AUTOSAVE), SaveName(GOBLIN_AMBUSH, AutosaveService.AUTOSAVE))

        // When
        autosave(inTheHallway)
        autosave(keeping.aRunOf(GOBLIN_AMBUSH, "bot-4"))
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an autosave is the run as its format writes it`() {
        // Given
        val expected = keeping.saveOf(inTheHallway)

        // When
        autosave(inTheHallway)
        val actual = runUnder(SaveName(HAUNTED_HOUSE, AutosaveService.AUTOSAVE))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves keep is told as kept`() {
        // Given
        val expected = Saved.Kept

        // When
        val actual = autosave(inTheHallway)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves cannot keep is told why`() {
        // Given
        val expected = Saved.NotKept("No room is left on the disk")

        // When
        val actual = AutosaveService(RefusingChest(expected), StoppedClock())(inTheHallway)

        // Then
        assertEquals(expected, actual)
    }
}
