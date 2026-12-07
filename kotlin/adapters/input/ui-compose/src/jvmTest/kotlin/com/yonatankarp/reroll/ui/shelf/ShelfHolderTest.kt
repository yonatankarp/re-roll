package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedListing
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

class ShelfHolderTest {
    @Test
    fun `the shelf is listing until the adventures have been listed`() {
        // Given
        val table = TestScope()
        val expected = ShelfScreen.Listing

        // When
        val actual = ShelfHolder(aShelfOf(THE_OLD_ROAD), table, StandardTestDispatcher(table.testScheduler)).screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf shows the adventures in the order the game lists them`() {
        // Given
        val table = TestScope()
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD, THE_LIGHTHOUSE, MERE_LANE), table, StandardTestDispatcher(table.testScheduler))
        val expected = ShelfScreen.Listed(listOf(MERE_LANE, THE_LIGHTHOUSE, THE_OLD_ROAD).map(PluginId::of))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bookcase with no adventures gives an empty shelf`() {
        // Given
        val table = TestScope()
        val holder = ShelfHolder(aShelfOf(), table, StandardTestDispatcher(table.testScheduler))
        val expected = ShelfScreen.Listed(emptyList())

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures are listed once however often the shelf is read`() {
        // Given
        val table = TestScope()
        val listing = WatchedListing(THE_OLD_ROAD)
        val holder = ShelfHolder(listing, table, StandardTestDispatcher(table.testScheduler))
        val expected = 1

        // When
        table.advanceUntilIdle()
        repeat(3) { holder.screen.value }
        val actual = listing.askedOn.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures are listed on the worker, off the thread that draws`() {
        // Given
        val listing = WatchedListing(THE_OLD_ROAD)
        val expected = listOf(WORKER)

        // When
        Executors.newSingleThreadExecutor { Thread(it, WORKER) }.asCoroutineDispatcher().use { worker ->
            runBlocking {
                ShelfHolder(listing, this, worker).screen.first { it is ShelfScreen.Listed }
            }
        }
        val actual = listing.askedOn

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val WORKER = "the shelf's worker"
    }
}
