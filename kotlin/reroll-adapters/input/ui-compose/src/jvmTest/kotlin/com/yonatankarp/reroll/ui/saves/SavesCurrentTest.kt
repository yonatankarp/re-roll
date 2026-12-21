package com.yonatankarp.reroll.ui.saves

import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.application.port.input.play.Session
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

// The saves screen's holder opened from the old road walked from seed 1, beside a save the player kept of it and the
// autosave of a walk from seed 2.
class SavesCurrentTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val oldRoad = PluginId.of(THE_OLD_ROAD)
    private val walking = aWalkOnTheOldRoad("1")
    private val chest = Chest().apply {
        keep(aWalkOnTheOldRoad("2"), "2-autosave", SaveCard.Kind.Autosave)
        keep(walking, "at the ford")
        this(walking)
    }

    private fun theSavesFrom(playing: Session?) =
        SavesHolder(chest, chest.deleteSave, thePictures(), table, worker, StoppedClock(), TimeZone.UTC, playing)

    private fun SavesHolder.loadable(): List<SaveEntry.Loadable> {
        table.advanceUntilIdle()
        return when (val screen = screen.value) {
            SavesScreen.Listing, is SavesScreen.Failed -> error("The saves are not listed")
            is SavesScreen.Listed -> screen.saves.filterIsInstance<SaveEntry.Loadable>()
        }
    }

    @Test
    fun `opened from a run its own autosave alone is marked current`() {
        // Given
        val expected = listOf(SaveName(oldRoad, "1-autosave"))

        // When
        val actual = theSavesFrom(walking).loadable().filter { it.current }.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `opened from no run no save is marked current`() {
        // Given
        val expected = emptyList<SaveName>()

        // When
        val actual = theSavesFrom(null).loadable().filter { it.current }.map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the current save is read out as current`() {
        // Given
        val expected = true

        // When
        val actual = theSavesFrom(walking).loadable().single { it.current }.label.endsWith(", $CURRENT")

        // Then
        assertEquals(expected, actual)
    }
}
