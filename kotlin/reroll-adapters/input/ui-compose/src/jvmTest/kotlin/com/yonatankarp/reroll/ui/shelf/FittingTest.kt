package com.yonatankarp.reroll.ui.shelf

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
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

    private companion object {
        /** A size's percent of the book's own. */
        const val PERCENT = 100f

        /** Half a size. */
        const val HALF = 0.5f
    }
}
