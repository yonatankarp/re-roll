package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.NOON
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTED
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_TITLE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

// The saves the shelf offers: the newest to continue and the count of all of them, over saves of the old road.
class ShelfSavesTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val oldRoad = PluginId.of(THE_OLD_ROAD)

    /** The shelf over [chest], at an hour past noon in UTC unless [clock] says otherwise. */
    private fun aShelfOver(chest: Chest, clock: Clock = StoppedClock(), gallery: Gallery = Gallery()) =
        ShelfHolder(aShelfOf(THE_OLD_ROAD), thePictures(gallery), chest, table, worker, clock, TimeZone.UTC)

    private fun ShelfHolder.listed(): ShelfScreen.Listed {
        table.advanceUntilIdle()
        return when (val screen = screen.value) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> error("The shelf is not listed")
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
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.save?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a runs earlier autosave is never the one to continue though it is the newest`() {
        // Given
        val chest = Chest().apply {
            keep(aWalkOnTheOldRoad(), "4f2a-autosave", SaveCard.Kind.Autosave)
            keepAsTheEarlierAutosave(aWalkOnTheOldRoad(at = "fight"), "4f2a-earlier-autosave")
        }
        val expected = SaveName(oldRoad, "4f2a-autosave")

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.save?.name

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save with no card or a damaged one is never the one to continue`() {
        // Given
        val chest = Chest(
            alsoListed = listOf(
                ListedSave.Kept(SaveName(oldRoad, "bare"), cardOf(THE_OLD_ROAD), null),
                ListedSave.Damaged(SaveName(oldRoad, "torn"), "cut short"),
            ),
        )
        val expected: ShelfScreen.Continuing? = null

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue tells who the save shows and where its story stands`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(at = "fight"), "kept", hero = "Ash, Human fighter · 9 of 12 Hit points") }
        val expected = "Ash, Human fighter · 9 of 12 Hit points · $THE_AMBUSH_TITLE"

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.where

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue of a save that shows neither who nor where tells no where`() {
        // Given
        val bare = SaveCard(SaveCard.Kind.Manual, NOON, null, null, null, false)
        val chest = Chest(alsoListed = listOf(ListedSave.Kept(SaveName(oldRoad, "kept"), cardOf(THE_OLD_ROAD), bare)))
        val expected: String? = null

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.where

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue tells how long ago its save was kept`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        val expected = "1 hr. ago"

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue tells the date of a save kept a week before or more`() {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        val expected = "Dec 8, 2026, 12:00 PM"

        // When
        val actual = aShelfOver(chest, StoppedClock(NOON + 8.days)).apply { showSaves() }.listed().continuing?.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue shows the painting of the scene its save was kept in once it is read`() {
        // Given
        val gallery = Gallery()
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "kept") }
        val expected = true to true

        // When
        val painted = aShelfOver(chest, gallery = gallery).apply { showSaves() }.listed().continuing?.painting != null
        val actual = painted to (ROAD_PAINTED in gallery.asked.map { it.first })

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `continue of a save whose card names no painting has none`() {
        // Given
        val bare = SaveCard(SaveCard.Kind.Manual, NOON, null, null, null, false)
        val chest = Chest(alsoListed = listOf(ListedSave.Kept(SaveName(oldRoad, "kept"), cardOf(THE_OLD_ROAD), bare)))
        val expected = null

        // When
        val actual = aShelfOver(chest).apply { showSaves() }.listed().continuing?.painting

        // Then
        assertEquals(expected, actual)
    }
}
