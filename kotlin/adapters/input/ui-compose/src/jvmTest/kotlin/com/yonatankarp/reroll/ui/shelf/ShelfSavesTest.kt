package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.theGallery
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The saves the shelf offers: the newest to continue and the count of all of them, over saves of the old road.
class ShelfSavesTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val oldRoad = PluginId.of(THE_OLD_ROAD)

    private fun aShelfOver(chest: Chest) = ShelfHolder(aShelfOf(THE_OLD_ROAD), theGallery(), chest, table, worker)

    private fun ShelfHolder.listed(): ShelfScreen.Listed {
        table.advanceUntilIdle()
        return when (val screen = screen.value) {
            ShelfScreen.Listing -> error("The shelf is not listed")
            is ShelfScreen.Listed -> screen
        }
    }

    @Test
    fun `the saves are listed only once the shelf is shown`() {
        // Given
        val chest = Chest()
        val shelf = aShelfOver(chest)
        shelf.listed()
        val expected = 0 to 1

        // When
        val before = chest.listed
        shelf.showSaves()
        shelf.listed()
        val actual = before to chest.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saves are listed afresh each time the shelf is shown`() {
        // Given
        val chest = Chest()
        val shelf = aShelfOver(chest).apply { showSaves() }
        shelf.listed()
        chest.keep(aWalkOnTheOldRoad(), "later")
        val expected = listOf(SaveName(oldRoad, "later"))

        // When
        shelf.showSaves()
        val actual = shelf.listed().saves.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves listed before the adventures are shown with them`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        val shelf = aShelfOver(chest)
        val expected = listOf(SaveName(oldRoad, "kept"))

        // When
        shelf.showSaves()
        val actual = shelf.listed().saves.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the newest save that plays on is the one to continue`() {
        // Given
        val chest = Chest().apply {
            keep(aWalkOnTheOldRoad(), "older")
            keep(aWalkOnTheOldRoad(at = "fight"), "newer")
            keep(aWalkOnTheOldRoad(at = "safe-road"), "ended", ended = true)
        }
        val expected = SaveName(oldRoad, "newer")

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().latest?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with no card or a damaged one is never the one to continue`() {
        // Given
        val listed = listOf(
            ListedSave.Kept(SaveName(oldRoad, "bare"), cardOf(THE_OLD_ROAD), null),
            ListedSave.Damaged(SaveName(oldRoad, "torn"), "cut short"),
        )
        val expected: ListedSave.Kept? = null

        // When
        val actual = ShelfScreen.Listed(emptyList(), saves = listed).latest

        // Then
        assertEquals(expected, actual)
    }
}
