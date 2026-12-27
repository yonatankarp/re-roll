package com.yonatankarp.reroll.ui.shelf

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.textsThatDoNotFit
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.test.Test
import kotlin.test.assertEquals

// The lighthouse's title on the leather plate a phone's card draws where it has no cover, across the plate's room
// inside its small cover's width, at each text size: every line ends between words.
@OptIn(ExperimentalTestApi::class)
class FittingTest {
    private val title = titleOf(THE_LIGHTHOUSE)

    /** The words of [title] broken across two lines where it is set in [style] across [room] pixels. */
    private fun TextLayoutResult.brokenWords(): List<String> = (0 until lineCount).mapNotNull { line ->
        val end = getLineEnd(line, visibleEnd = true)
        title.substring(getLineStart(line)).takeIf { end < title.length && title[end] != ' ' }
    }

    @Test
    fun `a plates title breaks no word at any text size`() = onAPhone {
        // Given
        val broken = mutableMapOf<TextSize, List<String>>()
        val expected = TextSize.entries.associateWith { emptyList<String>() }

        // When
        setContent {
            BookTheme {
                TextSize.entries.forEach { size ->
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, size.percent / PERCENT)) {
                        val measurer = rememberTextMeasurer()
                        val room = with(LocalDensity.current) { (Sizes.thumbWidth - Sizes.near * 2).roundToPx() }
                        val style: TextStyle = measurer.fitting(title, MaterialTheme.typography.labelMedium, room)
                        broken[size] = measurer.measure(title, style, constraints = Constraints(maxWidth = room)).brokenWords()
                    }
                }
            }
        }
        waitForIdle()
        val actual = broken.toMap()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title that fits no room is set at half its size and no smaller`() = onAPhone {
        // Given
        var set: TextStyle? = null
        var given: TextStyle? = null

        // When
        setContent {
            BookTheme {
                given = MaterialTheme.typography.labelMedium
                set = rememberTextMeasurer().fitting(title, MaterialTheme.typography.labelMedium, room = 1)
            }
        }
        waitForIdle()
        val expected = given!!.fontSize * HALF
        val actual = set!!.fontSize

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plates long title on a phone at the largest text is set to fit down the plate as well as across`() = onAPhone {
        // Given
        plate(Modifier.width(Sizes.thumbWidth).aspectRatio(THUMB))
        val expected = listOf(true, true)

        // When
        val actual = listOf(onAllNodesWithText(LONG_TITLE, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty(), textsThatDoNotFit().isEmpty())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plate with no room for its title is left bare`() = onAPhone {
        // Given
        plate(Modifier.size(0.dp))
        val expected = 0

        // When
        val actual = onAllNodesWithText(LONG_TITLE, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plate with room across but none down for its title is left bare`() = onAPhone {
        // Given
        plate(Modifier.width(WIDE_PLATE).height(0.dp))
        val expected = 0

        // When
        val actual = onAllNodesWithText(LONG_TITLE, useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a title set smaller to fit down its plate closes up its lines as much`() = onAPhone {
        // Given
        var given: TextStyle? = null
        var set: TextStyle? = null

        // When
        setContent {
            BookTheme {
                given = MaterialTheme.typography.labelMedium
                set = rememberTextMeasurer().fitting(LONG_TITLE, MaterialTheme.typography.labelMedium, room = WIDE_ROOM, tall = 1)
            }
        }
        waitForIdle()
        val book = checkNotNull(given)
        val fitted = checkNotNull(set)
        val expected = book.lineHeight.value / book.fontSize.value
        val actual = fitted.lineHeight.value / fitted.fontSize.value

        // Then
        assertEquals(expected, actual, RATIO)
    }

    @Test
    fun `a plates title is lettered the same at the largest text as at the regular`() = onAPhone {
        // Given
        setContent {
            BookTheme {
                Row {
                    AtTextSize(TextSize.Regular) { Box(Modifier.width(Sizes.thumbWidth).aspectRatio(THUMB)) { Cover(LONG_TITLE, null) } }
                    AtTextSize(TextSize.Largest) { Box(Modifier.width(Sizes.thumbWidth).aspectRatio(THUMB)) { Cover(LONG_TITLE, null) } }
                }
            }
        }
        waitForIdle()

        // When
        val sizes = onAllNodesWithText(LONG_TITLE, useUnmergedTree = true).fetchSemanticsNodes().map { it.size }
        val expected = 2 to true
        val actual = sizes.size to (sizes.distinct().size == 1)

        // Then
        assertEquals(expected, actual)
    }

    /** A leather plate with no cover, of the size [room] gives, its title [LONG_TITLE], at the largest text. */
    private fun ComposeUiTest.plate(room: Modifier) {
        setContent { AtTextSize(TextSize.Largest) { BookTheme { Box(room) { Cover(LONG_TITLE, null) } } } }
        waitForIdle()
    }

    private companion object {
        /** A size's percent of the book's own. */
        const val PERCENT = 100f

        /** Half a size. */
        const val HALF = 0.5f

        /** A phone's small cover, four wide to five tall. */
        const val THUMB = 4f / 5f

        /** Room in pixels across which every word fits. */
        const val WIDE_ROOM = 10_000

        /** How near two ratios of line to type are taken as the same. */
        const val RATIO = 0.001f

        /** A plate wide enough for every word of [LONG_TITLE]. */
        val WIDE_PLATE = 300.dp

        const val LONG_TITLE = "The Lighthouse of Tobias Brightwater at Gull Point"
    }
}
