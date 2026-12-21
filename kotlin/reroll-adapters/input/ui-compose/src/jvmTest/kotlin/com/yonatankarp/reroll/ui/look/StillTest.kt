package com.yonatankarp.reroll.ui.look

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toPixelMap
import com.yonatankarp.reroll.application.port.input.shown.Card
import com.yonatankarp.reroll.ui.fixtures.ELSEWHERE
import com.yonatankarp.reroll.ui.fixtures.ON_THE_SHELF
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.settled
import com.yonatankarp.reroll.ui.frame.Drawer
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.moment.MomentCard
import com.yonatankarp.reroll.ui.table.turnsIn
import kotlin.test.Test
import kotlin.test.assertEquals

// Where the system asks for less motion, each thing that moves or fades in is drawn whole from its first frames, timed
// by the test's own clock.
@OptIn(ExperimentalTestApi::class)
class StillTest {
    private val treasure: Card = RecordedView.of("card-treasure").card

    /** The window's pixels as they are drawn now, told by a digest of them. */
    private fun ComposeUiTest.drawn(): Int = onRoot().captureToImage().toPixelMap().buffer.contentHashCode()

    /** Where the sheet's words stand in the window now. */
    private fun ComposeUiTest.sheetsWords(): Rect = onNodeWithText(ON_THE_SHELF).fetchSemanticsNode().boundsInWindow

    /**
     * [coming] shown under the book's theme asking for less motion: what [seen] tells of it in its first frames, and
     * once settled.
     */
    private fun ComposeUiTest.firstFramesAndSettled(seen: ComposeUiTest.() -> Any = { drawn() }, coming: @Composable () -> Unit): Pair<Any?, Any?> {
        var shown by mutableStateOf(false)
        setContent { BookTheme(still = true) { if (shown) coming() } }
        settled()
        mainClock.autoAdvance = false
        shown = true
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        val first = seen()
        mainClock.advanceTimeBy(SETTLING_MILLIS)
        return first to seen()
    }

    @Test
    fun `a page is whole from its first frames`() = inADesktopWindow {
        // Given
        val (first, last) = firstFramesAndSettled { Text(ON_THE_SHELF, Modifier.turnsIn(ON_THE_SHELF)) }
        val expected = last

        // When
        val actual = first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a moment's card stands in place from its first frames with no glint`() = inADesktopWindow {
        // Given
        val (first, last) = firstFramesAndSettled { MomentCard(treasure) }
        val expected = last

        // When
        val actual = first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a desktop's drawer is in place from its first frames`() = inADesktopWindow {
        // Given
        val (first, last) = firstFramesAndSettled { Drawer(ELSEWHERE, WidthClass.Desktop, onClose = {}) { Text(ON_THE_SHELF) } }
        val expected = last

        // When
        val actual = first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a phone's sheet is up from its first frames`() = onAPhone {
        // Given
        val (first, last) = firstFramesAndSettled({ sheetsWords() }) { Drawer(ELSEWHERE, WidthClass.Phone, onClose = {}) { Text(ON_THE_SHELF) } }
        val expected = last

        // When
        val actual = first

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        // Longer than anything the book draws takes to come in.
        const val SETTLING_MILLIS = 3_000L

        // The frames a thing takes to be laid out and drawn once it is asked for.
        const val FRAMES = 4
    }
}
