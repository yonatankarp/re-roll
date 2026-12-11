package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.save.Saved
import kotlin.test.Test
import kotlin.test.assertEquals

// The house from bot-3, saved past the cellar door.
class SaveRunTest {
    private val keeping = Keeping()
    private val pastTheDoor = keeping.aRunOf(HAUNTED_HOUSE, "bot-3").answering("0")

    @Test
    fun `a run is saved among its adventures saves under the name given`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, "footsteps"))

        // When
        SaveRunService(keeping.chest)(pastTheDoor, "footsteps")
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name ending as the games autosaves do is not kept and nothing is written`() {
        // Given
        val expected = Saved.NotKept("A save's name cannot end in -autosave, as the game's own autosaves do") to emptySet<SaveName>()

        // When
        val actual = SaveRunService(keeping.chest)(pastTheDoor, "bot-3-autosave") to keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name holding autosave elsewhere than at its end is kept`() {
        // Given
        val expected = setOf(SaveName(HAUNTED_HOUSE, "autosave-by-the-door"), SaveName(HAUNTED_HOUSE, "autosave"))

        // When
        listOf("autosave-by-the-door", "autosave").forEach { SaveRunService(keeping.chest)(pastTheDoor, it) }
        val actual = keeping.chest.names

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saving a run keeps it once`() {
        // Given
        val expected = 1

        // When
        SaveRunService(keeping.chest)(pastTheDoor, "footsteps")
        val actual = keeping.chest.written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saving a run writes it in its format once`() {
        // Given
        val expected = 1

        // When
        SaveRunService(keeping.chest)(pastTheDoor, "footsteps")
        val actual = keeping.saves.written

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves keep is told as kept`() {
        // Given
        val expected = Saved.Kept

        // When
        val actual = SaveRunService(keeping.chest)(pastTheDoor, "footsteps")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the saves cannot keep is told why`() {
        // Given
        val expected = Saved.NotKept("No room is left on the disk")

        // When
        val actual = SaveRunService(RefusingChest(expected))(pastTheDoor, "footsteps")

        // Then
        assertEquals(expected, actual)
    }
}
