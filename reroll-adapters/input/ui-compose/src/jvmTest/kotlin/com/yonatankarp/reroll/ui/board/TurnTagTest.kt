package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// A fighter's place in the turn order, tagged as an ordinal: "st", "nd" and "rd" after a last figure of 1, 2 and 3,
// "th" after the rest and after 11 to 13 whatever their last figure; and the tag of the one whose turn it is filled with
// ink, never gold.
@OptIn(ExperimentalTestApi::class)
class TurnTagTest {
    @Test
    fun `each place is written as its ordinal`() {
        // Given
        val places = listOf(1, 2, 3, 4, 11, 13, 21, 22, 23, 111)
        val expected = listOf("1st", "2nd", "3rd", "4th", "11th", "13th", "21st", "22nd", "23rd", "111th")

        // When
        val actual = places.map(::ordinal)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a place is read out as its ordinal in turn`() {
        // Given
        val expected = "2nd in turn"

        // When
        val actual = inTurn(2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tag of the one whose turn it is is filled with ink and has no gold in it`() = inADesktopWindow {
        // Given
        setContent { BookTheme(still = true) { TurnTag(1, acting = true, Modifier.testTag(TAG)) } }
        val expected = true to false

        // When
        val actual = inked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tag of one waiting their turn is not filled`() = inADesktopWindow {
        // Given
        setContent { BookTheme(still = true) { TurnTag(1, acting = false, Modifier.testTag(TAG)) } }
        val expected = false to false

        // When
        val actual = inked()

        // Then
        assertEquals(expected, actual)
    }

    /** Whether most of the tag is ink, and whether any of it is gold or gilt. */
    private fun androidx.compose.ui.test.ComposeUiTest.inked(): Pair<Boolean, Boolean> {
        val drawn = onNodeWithTag(TAG).captureToImage().toPixelMap()
        val pixels = (0 until drawn.width).flatMap { x -> (0 until drawn.height).map { y -> drawn[x, y] } }
        val ink = pixels.count { it.near(Scheme.Light.ink) }
        return (ink * 2 > pixels.size) to pixels.any { it.near(Scheme.Light.gold) || it.near(Scheme.Light.gilt) }
    }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE

    private companion object {
        const val TAG = "turnTag"

        /** How near a pixel's channels are to a colour to be it, antialiasing aside. */
        const val CLOSE = 0.06f
    }
}
