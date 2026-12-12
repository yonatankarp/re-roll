package com.yonatankarp.reroll.ui.saves

import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.THAT_DID_NOT_WORK
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals

// The saved games of the old road where listing or deleting them throws, as on a disk that cannot be read, and once
// the disk is mended and the player tries again.
class SavesFailuresTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val onTheRoad = aWalkOnTheOldRoad()

    private fun theSaves(chest: Chest) = SavesHolder(chest, chest.deleteSave, thePictures(), table, worker, StoppedClock(), TimeZone.UTC)

    private fun aChestHolding(vararg names: String) = Chest().apply { names.forEach { keep(onTheRoad, it) } }

    private val SavesScreen.listed: SavesScreen.Listed
        get() = when (this) {
            SavesScreen.Listing, is SavesScreen.Failed -> error("The saves are not listed")
            is SavesScreen.Listed -> this
        }

    @Test
    fun `saves that cannot be listed leave the screen failed with what went wrong`() {
        // Given
        val holder = theSaves(aChestHolding("kept").apply { unlistable = DISK_UNREADABLE })
        val expected = SavesScreen.Failed(Notice(THAT_DID_NOT_WORK, listOf(DISK_UNREADABLE)))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again once the disk is mended lists the saves`() {
        // Given
        val chest = aChestHolding("kept").apply { unlistable = DISK_UNREADABLE }
        val holder = theSaves(chest)
        table.advanceUntilIdle()
        chest.unlistable = null
        val expected = listOf("kept")

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = holder.screen.value.listed.saves.map { it.name.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again twice before the saves are listed lists them once`() {
        // Given
        val chest = aChestHolding("kept").apply { unlistable = DISK_UNREADABLE }
        val holder = theSaves(chest)
        table.advanceUntilIdle()
        chest.unlistable = null
        val expected = 2

        // When
        holder.retry()
        holder.retry()
        table.advanceUntilIdle()
        val actual = chest.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose deleting throws stays listed and the player is told what went wrong`() {
        // Given
        val holder = theSaves(aChestHolding("kept").apply { undeletableDisk = DISK_UNREADABLE })
        val save = holder.apply { table.advanceUntilIdle() }.screen.value.listed.saves.single()
        val expected = listOf(save) to Notice("${save.label} couldn't be deleted.", listOf(DISK_UNREADABLE))

        // When
        holder.askToDelete(save)
        holder.delete()
        table.advanceUntilIdle()
        val actual = holder.screen.value.listed.let { it.saves to it.refusal }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no other save is asked about while one is being deleted`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second"))
        val (newest, oldest) = holder.apply { table.advanceUntilIdle() }.screen.value.listed.saves
        holder.askToDelete(newest)
        holder.delete()
        val expected: SaveEntry? = null

        // When
        holder.askToDelete(oldest)
        val actual = holder.screen.value.listed.deleting

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once a save is deleted another may be asked about`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second"))
        val (newest, oldest) = holder.apply { table.advanceUntilIdle() }.screen.value.listed.saves
        holder.askToDelete(newest)
        holder.delete()
        table.advanceUntilIdle()
        val expected = oldest

        // When
        holder.askToDelete(oldest)
        val actual = holder.screen.value.listed.deleting

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once a save could not be deleted it may be asked about again`() {
        // Given
        val holder = theSaves(aChestHolding("kept").apply { undeletableDisk = DISK_UNREADABLE })
        val save = holder.apply { table.advanceUntilIdle() }.screen.value.listed.saves.single()
        holder.askToDelete(save)
        holder.delete()
        table.advanceUntilIdle()
        val expected: SaveEntry = save

        // When
        holder.askToDelete(save)
        val actual = holder.screen.value.listed.deleting

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a try again that fails again is told as a failure of its own`() {
        // Given
        val holder = theSaves(aChestHolding("kept").apply { unlistable = DISK_UNREADABLE })
        table.advanceUntilIdle()
        val expected = SavesScreen.Failed(Notice(THAT_DID_NOT_WORK, listOf(DISK_UNREADABLE)), attempt = 1)

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }
}
