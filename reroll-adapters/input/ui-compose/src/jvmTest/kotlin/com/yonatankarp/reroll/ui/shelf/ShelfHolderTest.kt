package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.THE_BRIDGE
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_MILL
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_TOWER
import com.yonatankarp.reroll.ui.fixtures.THE_WELL
import com.yonatankarp.reroll.ui.fixtures.WatchedListing
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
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
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    @Test
    fun `the shelf is listing until the adventures have been listed`() {
        // Given
        val expected = ShelfScreen.Listing

        // When
        val actual = ShelfHolder(aShelfOf(THE_OLD_ROAD), thePictures(), Chest(), table, worker).screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shelf shows the adventures in the order the game lists them by title`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_LIGHTHOUSE, MERE_LANE, THE_OLD_ROAD), thePictures(), Chest(), table, worker)
        val expected = listOf(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE).map(::cardOf)

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.adventures

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bookcase with no adventures gives an empty shelf`() {
        // Given
        val holder = ShelfHolder(aShelfOf(), thePictures(), Chest(), table, worker)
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
        val listing = WatchedListing(THE_OLD_ROAD)
        val holder = ShelfHolder(listing, thePictures(), Chest(), table, worker)
        val expected = 1

        // When
        table.advanceUntilIdle()
        repeat(3) { holder.screen.value }
        val actual = listing.askedOn.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures and their covers are read on the worker off the thread that draws`() {
        // Given
        val listing = WatchedListing(THE_OLD_ROAD)
        val gallery = Gallery()
        val expected = listOf(WORKER, WORKER)

        // When
        Executors.newSingleThreadExecutor { Thread(it, WORKER) }.asCoroutineDispatcher().use { worker ->
            runBlocking {
                ShelfHolder(listing, thePictures(gallery), Chest(), this, worker).screen.first { it.adventures.isNotEmpty() }
            }
        }
        val actual = listing.askedOn + gallery.asked.map { (_, thread) -> thread }

        // Then
        assertEquals(expected, actual)
    }

    // The old road's and Mere Lane's covers are pictures; the tower's bytes are none, the well's are not there, and
    // the lighthouse names no cover.
    @Test
    fun `once listed each adventure whose cover is a picture shows it`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD, THE_TOWER, THE_WELL, MERE_LANE, THE_LIGHTHOUSE), thePictures(), Chest(), table, worker)
        val expected = setOf(THE_OLD_ROAD, MERE_LANE).map(PluginId::of).toSet()

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.covers.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover whose reading fails leaves its card without one and the others shown`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_BRIDGE, THE_OLD_ROAD), thePictures(), Chest(), table, worker)
        val expected = setOf(PluginId.of(THE_OLD_ROAD))

        // When
        table.advanceUntilIdle()
        val actual = holder.screen.value.covers.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each cover is read once from where its card says it is`() {
        // Given
        val gallery = Gallery()
        ShelfHolder(aShelfOf(THE_OLD_ROAD, THE_LIGHTHOUSE, THE_WELL), thePictures(gallery), Chest(), table, worker)
        val expected = listOf(THE_OLD_ROAD, THE_WELL).map { cardOf(it).cover }

        // When
        table.advanceUntilIdle()
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the filter keeps what the player typed and the shelf shows what it matches`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD, THE_MILL, MERE_LANE), thePictures(), Chest(), table, worker)
        table.advanceUntilIdle()
        val expected = "mill " to listOf(cardOf(THE_MILL))

        // When
        holder.filter("mill ")
        val actual = holder.screen.value.filtered

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `filtering keeps the covers already read`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD, THE_MILL, MERE_LANE), thePictures(), Chest(), table, worker)
        table.advanceUntilIdle()
        val expected = setOf(THE_OLD_ROAD, MERE_LANE).map(PluginId::of).toSet()

        // When
        holder.filter("mill")
        val actual = holder.screen.value.covers.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a filter typed while the shelf is listing changes nothing`() {
        // Given
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD), thePictures(), Chest(), table, worker)
        val expected = ShelfScreen.Listing

        // When
        holder.filter("mill")
        val actual = holder.screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each folder of adventures linked from elsewhere is told on the shelf`() {
        // Given
        val outside = listOf("plugins", "books")
        val holder = ShelfHolder(aShelfOf(THE_OLD_ROAD, outside = outside), thePictures(), Chest(), table, worker)
        val expected = outside.map(::linkedAway)

        // When
        table.advanceUntilIdle()
        val actual = (holder.screen.value as? ShelfScreen.Listed)?.unread

        // Then
        assertEquals(expected, actual)
    }

    /** The adventures the shelf shows, none while it is listing. */
    private val ShelfScreen.adventures
        get() = when (this) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> emptyList()
            is ShelfScreen.Listed -> adventures
        }

    /** What the filter holds and the adventures it shows, nothing while the shelf is listing. */
    private val ShelfScreen.filtered
        get() = when (this) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> "" to emptyList()
            is ShelfScreen.Listed -> filter to shown
        }

    /** The covers the shelf has read, none while it is listing. */
    private val ShelfScreen.covers
        get() = when (this) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> emptyMap()
            is ShelfScreen.Listed -> covers
        }

    private companion object {
        const val WORKER = "the shelf's worker"
    }
}
