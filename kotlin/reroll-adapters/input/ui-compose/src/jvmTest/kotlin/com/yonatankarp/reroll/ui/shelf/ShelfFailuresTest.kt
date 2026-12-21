package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.ui.fixtures.BrokenListing
import com.yonatankarp.reroll.ui.fixtures.CANNOT_READ_THE_MENU
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.DISK_UNREADABLE
import com.yonatankarp.reroll.ui.fixtures.HeldListing
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.frame.Notice
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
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
        val holder = ShelfHolder(BrokenListing(DISK_UNREADABLE), thePictures(), Chest(), table, worker)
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
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD), thePictures(), Chest().apply { unlistable = DISK_UNREADABLE }, table, worker)
        val expected = unreadable

        // When
        holder.showSaves()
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
        val holder = ShelfHolder(listing, thePictures(), chest, table, worker).apply { showSaves() }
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
        val holder = ShelfHolder(listing, thePictures(), Chest(), table, worker)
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
        val holder = ShelfHolder(listing, thePictures(), Chest(), table, worker)
        table.advanceUntilIdle()
        val expected = 1

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = listing.asked

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adventures listed only after the saves failed leave the shelf failed`() {
        // Given
        val threads = Executors.newFixedThreadPool(2)
        val listing = HeldListing()
        val holder = ShelfHolder(listing, thePictures(), Chest().apply { unlistable = DISK_UNREADABLE }, table, threads.asCoroutineDispatcher())
        holder.showSaves()
        table.advanceUntilIdle()
        // The saves fail on a thread of their own while the adventures are still held on the other.
        repeat(TRIES) { if (holder.screen.value !is ShelfScreen.Failed) table.advanceUntilIdle().also { Thread.sleep(TRY_MILLIS) } }
        val expected = unreadable

        // When
        listing.close()
        threads.shutdown()
        threads.awaitTermination(TRIES * TRY_MILLIS, TimeUnit.MILLISECONDS)
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a try again that fails again is told as a failure of its own`() {
        // Given
        val holder = ShelfHolder(BrokenListing(DISK_UNREADABLE), thePictures(), Chest(), table, worker)
        table.advanceUntilIdle()
        val expected = unreadable.copy(attempt = 1)

        // When
        holder.retry()
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** How many times, and how many milliseconds apart, the saves' failure on its own thread is waited for. */
        const val TRIES = 500
        const val TRY_MILLIS = 10L
    }
}
