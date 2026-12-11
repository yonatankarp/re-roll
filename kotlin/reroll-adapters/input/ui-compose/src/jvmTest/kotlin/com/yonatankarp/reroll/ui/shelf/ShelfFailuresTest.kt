package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.CANNOT_READ_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// The shelf where the game cannot read its adventures or its saves, as on a disk that cannot be read, and once the
// disk is mended and the player tries again.
class ShelfFailuresTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val unreadable = ShelfScreen.Failed(Notice(CANNOT_READ_THE_MENU, listOf(DISK_UNREADABLE)))

    @Test
    fun `adventures that cannot be listed leave the shelf failed with what went wrong`() {
        // Given
        val holder = ShelfHolder(BrokenListing(DISK_UNREADABLE), theGallery(), Chest(), table, worker)
        val expected = unreadable

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves that cannot be listed leave the shelf failed with what went wrong`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD), theGallery(), Chest().apply { unlistable = DISK_UNREADABLE }, table, worker)
        val expected = unreadable

        // When
        holder.showSaves()
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adventures listed after the saves failed leave the shelf failed`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD), theGallery(), Chest().apply { unlistable = DISK_UNREADABLE }, table, worker)
        holder.showSaves()
        val expected = unreadable

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again once the disk is mended shows the adventures and the saves`() {
        // Given
        val listing = BrokenListing(DISK_UNREADABLE)
        val chest = Chest().apply { unlistable = DISK_UNREADABLE }
        val holder = ShelfHolder(listing, theGallery(), chest, table, worker).apply { showSaves() }
        table.advanceUntilIdle()
        listing.mended = true
        chest.unlistable = null
        val expected = listOf(cardOf(THE_OLD_ROAD)) to 2

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = when (val screen = holder.screen.value) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> null
            is ShelfScreen.Listed -> screen.adventures
        } to chest.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again twice before the shelf is listed lists the adventures once`() {
        // Given
        val listing = BrokenListing(DISK_UNREADABLE)
        val holder = ShelfHolder(listing, theGallery(), Chest(), table, worker)
        table.advanceUntilIdle()
        listing.mended = true
        val expected = 2

        // When
        holder.retry()
        holder.retry()
        table.advanceUntilIdle()
        val actual = listing.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying again on a shelf that has not failed lists nothing again`() {
        // Given
        val listing = BrokenListing(DISK_UNREADABLE).apply { mended = true }
        val holder = ShelfHolder(listing, theGallery(), Chest(), table, worker)
        table.advanceUntilIdle()
        val expected = 1

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = listing.asked

        // Then
        assertEquals(expected, actual)
    }
}
