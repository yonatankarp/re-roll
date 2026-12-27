package com.yonatankarp.reroll.ui.dice

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The dagger's 13 rising to 19 on the table, as drawn: the sum beside the die still counting a moment before the total
// is reached, and where the system asks for less motion, the end frame from the first.
@OptIn(ExperimentalTestApi::class)
class CountUpTest {
    private var still by mutableStateOf(false)

    private fun ComposeUiTest.theDaggerThrown() {
        mainClock.autoAdvance = false
        setContent { key(still) { BookTheme(still = still) { ThrownDice(listOf(THE_DAGGER_THROWN), onDone = {}) } } }
    }

    private fun ComposeUiTest.drawn(): List<Color> {
        val pixels = onRoot().captureToImage().toPixelMap()
        return (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { x -> pixels[x, y] } }
    }

    /** The dice, with the sum beside them, apart from the pill. */
    private fun ComposeUiTest.dice(): List<Color> {
        val pixels = onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).captureToImage().toPixelMap()
        return (0 until pixels.height).flatMap { y -> (0 until pixels.width).map { x -> pixels[x, y] } }
    }

    @Test
    fun `with less motion the dice show their end frame from the first`() = inADesktopWindow {
        // Given
        theDaggerThrown()
        mainClock.advanceTimeBy(RISEN)
        val expected = drawn()

        // When
        still = true
        mainClock.advanceTimeByFrame()
        val actual = drawn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the sum beside the die still counts a moment before it reaches the total`() = inADesktopWindow {
        // Given
        theDaggerThrown()
        mainClock.advanceTimeBy(COUNTING)
        val expected = dice()

        // When
        mainClock.advanceTimeBy(RISEN - COUNTING)
        val actual = dice()

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the dice are still once the total is reached`() = inADesktopWindow {
        // Given
        theDaggerThrown()
        mainClock.advanceTimeBy(RISEN)
        val expected = dice()

        // When
        mainClock.advanceTimeBy(A_WHILE)
        val actual = dice()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** Well into the count, the face between the roll and the total, in milliseconds after the throw. */
        const val COUNTING = 1_220L

        /** The total reached and the pill shown, well before the dice are put away, in milliseconds after the throw. */
        const val RISEN = 1_500L

        /** A while longer at rest, still before the dice are put away, in milliseconds. */
        const val A_WHILE = 600L
    }
}
