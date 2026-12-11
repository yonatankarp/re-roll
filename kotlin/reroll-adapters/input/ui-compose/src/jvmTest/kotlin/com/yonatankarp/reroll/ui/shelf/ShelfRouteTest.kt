package com.yonatankarp.reroll.ui.shelf

import androidx.compose.runtime.SideEffect
import androidx.compose.ui.test.ExperimentalTestApi
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.WatchedListing
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShelfRouteTest {
    @Test
    fun `the game's shelf lists its adventures off the thread that draws`() = inADesktopWindow {
        // Given
        val listing = WatchedListing(THE_OLD_ROAD)
        var drawing = ""
        val expected = false

        // When
        setContent {
            SideEffect { drawing = Thread.currentThread().name }
            TheGame(listing, worker = Dispatchers.Default)
        }
        waitUntil(timeoutMillis = PATIENCE) { listing.askedOn.isNotEmpty() }
        val actual = drawing in listing.askedOn

        // Then
        assertEquals(expected, actual)
    }
}
