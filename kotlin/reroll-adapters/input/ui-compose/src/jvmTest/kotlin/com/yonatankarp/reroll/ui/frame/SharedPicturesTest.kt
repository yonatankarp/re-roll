package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.CONTINUE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_COVER
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTED
import com.yonatankarp.reroll.ui.fixtures.THE_AMBUSH_READS
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_READS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import kotlin.test.Test
import kotlin.test.assertEquals

// The game's screens share one cache of decoded pictures, made once for the game: what one screen decoded, another
// draws without reading it again.
@OptIn(ExperimentalTestApi::class)
class SharedPicturesTest {
    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.press(text: String, then: String) {
        onAllNodes(hasText(text, substring = true) and hasClickAction()).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(then) }
        waitForIdle()
    }

    /** The shelf of the old road over [gallery], a save on the road to continue, once its cover and painting are read. */
    private fun ComposeUiTest.aShelfToContinue(gallery: Gallery) {
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "on the road") }
        val read = theGallery(gallery)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), pictures = read, chest = chest) }
        waitUntil(timeoutMillis = PATIENCE) { shows(CONTINUE) }
        waitForIdle()
    }

    private fun Gallery.readsOf(path: PicturePath) = asked.count { (asked) -> asked == path }

    @Test
    fun `the cover the shelf drew is not decoded again for the setup`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        val read = theGallery(gallery)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), pictures = read) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        waitForIdle()
        val expected = listOf(OLD_ROAD_COVER)

        // When
        press(titleOf(THE_OLD_ROAD), BEGIN)
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    // The road has its own painting; the fight beyond it shows the adventure's cover.
    @Test
    fun `the cover the shelf drew is not decoded again for a new run begun from the setup`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        val read = theGallery(gallery)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), pictures = read) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        waitForIdle()
        press(titleOf(THE_OLD_ROAD), BEGIN)
        press(BEGIN, THE_ROAD_READS)
        val expected = 1

        // When
        press(HILL_PATH, THE_AMBUSH_READS)
        val actual = gallery.readsOf(OLD_ROAD_COVER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the painting the shelf drew for continuing is not decoded again for the saved games`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        aShelfToContinue(gallery)
        val expected = 1

        // When
        press(LOAD_A_GAME, LOAD_THIS_GAME)
        val actual = gallery.readsOf(ROAD_PAINTED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the painting the shelf drew for continuing is not decoded again for the run continued`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        aShelfToContinue(gallery)
        val expected = 1

        // When
        press(CONTINUE, THE_ROAD_READS)
        val actual = gallery.readsOf(ROAD_PAINTED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cover the shelf drew is not decoded again for the setup though the game was drawn again between`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        val read = theGallery(gallery)
        var dark by mutableStateOf(false)
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), pictures = read, dark = dark) }
        waitUntil(timeoutMillis = PATIENCE) { shows(titleOf(THE_OLD_ROAD)) }
        waitForIdle()
        dark = true
        waitForIdle()
        val expected = listOf(OLD_ROAD_COVER)

        // When
        press(titleOf(THE_OLD_ROAD), BEGIN)
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val HILL_PATH = "Take the hill path"
    }
}
