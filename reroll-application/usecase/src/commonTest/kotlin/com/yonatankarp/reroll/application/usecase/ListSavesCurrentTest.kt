package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// The saves listed from the haunted house played from bot-3, beside saves of other runs and the run's own.
class ListSavesCurrentTest {
    private val keeping = Keeping()
    private val inTheHallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
    private val listSaves = ListSavesService(keeping.shelf, keeping.chest)

    /** The run in the hallway autosaved, as the game does after each answer. */
    private fun autosaved() = AutosaveService(keeping.chest, StoppedClock())(inTheHallway)

    /** Another run's save kept under [name] of [adventure] by whoever [kind] names. */
    private fun kept(adventure: PluginId, name: String, kind: SaveCard.Kind = SaveCard.Kind.Autosave) =
        keeping.chest.write(SaveName(adventure, name), inTheHallway.saved(), aPlayersCard(NOON, kind))

    /** The names of the saves listed as current. */
    private fun List<ListedSave>.current(): List<SaveName> = filter { save ->
        when (save) {
            is ListedSave.Kept -> save.current
            is ListedSave.Damaged -> false
        }
    }.map { it.name }

    @Test
    fun `the autosave of the run being played is its current one`() {
        // Given
        autosaved()
        val expected = listOf(SaveName(HAUNTED_HOUSE, "bot-3-autosave"))

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `listed from no run no save is current`() {
        // Given
        autosaved()
        val expected = emptyList<SaveName>()

        // When
        val actual = listSaves().current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the player kept of the run being played is not current`() {
        // Given
        SaveRunService(keeping.chest, StoppedClock())(inTheHallway, "before the stairs")
        val expected = emptyList<SaveName>()

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the earlier autosave of the run being played is not current`() {
        // Given
        kept(HAUNTED_HOUSE, "bot-3-earlier-autosave")
        val expected = emptyList<SaveName>()

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the autosave of another run of the same adventure is not current`() {
        // Given
        kept(HAUNTED_HOUSE, "bot-5-autosave")
        val expected = emptyList<SaveName>()

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the autosave of a run from the same seed in another adventure is not current`() {
        // Given
        kept(GOBLIN_AMBUSH, "bot-3-autosave")
        val expected = emptyList<SaveName>()

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the run's own autosave is current among the others kept`() {
        // Given
        autosaved()
        kept(HAUNTED_HOUSE, "bot-5-autosave")
        kept(GOBLIN_AMBUSH, "bot-3-autosave")
        kept(HAUNTED_HOUSE, "bot-3-earlier-autosave")
        val expected = listOf(SaveName(HAUNTED_HOUSE, "bot-3-autosave"))

        // When
        val actual = listSaves(inTheHallway).current()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read is listed with no mark of its own`() {
        // Given
        val chest = RefusingChest(
            unread = SaveStore.Read.Missing,
            listed = listOf(SaveStore.Listed.Unreadable(SaveName(HAUNTED_HOUSE, "bot-3-autosave"), "the card is cut short")),
        )
        val expected = listOf(ListedSave.Damaged(SaveName(HAUNTED_HOUSE, "bot-3-autosave"), "the card is cut short"))

        // When
        val actual = ListSavesService(keeping.shelf, chest)(inTheHallway)

        // Then
        assertEquals(expected, actual)
    }
}
