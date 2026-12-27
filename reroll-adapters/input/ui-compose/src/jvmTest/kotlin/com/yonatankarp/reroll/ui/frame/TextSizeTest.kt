package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.yonatankarp.reroll.ui.fixtures.CHOOSE_AN_ADVENTURE
import com.yonatankarp.reroll.ui.fixtures.LARGER
import com.yonatankarp.reroll.ui.fixtures.SMALLER
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.largerBy
import com.yonatankarp.reroll.ui.fixtures.openTheMenu
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TextSizeTest {
    @Test
    fun `the steps up from the book's own size give the five text sizes up to the largest`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        openTheMenu()
        settled()
        val regular = headingHeight()
        val expected = listOf(100, 115, 130, 150, 175)

        // When
        val heights = listOf(regular) + List(LARGEST_STEP) {
            onNodeWithText(LARGER).performClick()
            settled()
            headingHeight()
        }
        val actual = heights.map { percentOf(it, regular) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step down after a step up brings the text back to its size`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        openTheMenu()
        settled()
        val expected = headingHeight()

        // When
        onNodeWithText(LARGER).performClick()
        onNodeWithText(SMALLER).performClick()
        settled()
        val actual = headingHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the book's own size a step down leaves the text as it is`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        openTheMenu()
        settled()
        val expected = headingHeight()

        // When
        onNodeWithText(SMALLER).performClick()
        settled()
        val actual = headingHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest size a step up leaves the text as it is`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        openTheMenu()
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        settled()
        val expected = headingHeight()

        // When
        onNodeWithText(LARGER).performClick()
        settled()
        val actual = headingHeight()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the book's own size the step down is said to be unavailable`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        openTheMenu()
        val expected = true

        // When
        val actual = SemanticsProperties.Disabled in onNodeWithText(SMALLER).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at the largest size the step up is said to be unavailable`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = true

        // When
        openTheMenu()
        repeat(LARGEST_STEP) { onNodeWithText(LARGER).performClick() }
        val actual = SemanticsProperties.Disabled in onNodeWithText(LARGER).fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system's text size scales the page's text too`() = inADesktopWindow {
        // Given
        var system by mutableFloatStateOf(1f)
        setContent {
            val window = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(window.density, system)) { TheGame(aShelfOf(THE_OLD_ROAD)) }
        }
        settled()
        val expected = headingHeight() * SYSTEM_SCALE

        // When
        system = SYSTEM_SCALE
        settled()
        val actual = headingHeight()

        // Then
        assertEquals(expected, actual, absoluteTolerance = TOLERANCE)
    }

    @Test
    fun `opening the menu again keeps the text at the size the player chose`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        largerBy(1)
        settled()
        val expected = headingHeight()

        // When
        openTheMenu()
        settled()
        val actual = headingHeight()

        // Then
        assertEquals(expected, actual)
    }

    /** [height] as a share of [regular], in percent to the nearest five, as text laid out on whole pixels allows. */
    private fun percentOf(height: Float, regular: Float): Int = (height / regular * 20).roundToInt() * 5

    /** How tall the shelf's heading's first line stands, which grows with its text, however many lines it wraps to. */
    private fun ComposeUiTest.headingHeight(): Float {
        val layouts = mutableListOf<TextLayoutResult>()
        val _ = onNodeWithText(CHOOSE_AN_ADVENTURE).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single().let { it.getLineBottom(0) - it.getLineTop(0) }
    }

    private companion object {
        /** The steps up from the book's own text size to the largest. */
        const val LARGEST_STEP = 4

        /** A system set to larger text, as a phone's or a computer's settings set it. */
        const val SYSTEM_SCALE = 1.3f

        /** How far a height may stray, its text laid out on whole pixels. */
        const val TOLERANCE = 1f
    }
}
