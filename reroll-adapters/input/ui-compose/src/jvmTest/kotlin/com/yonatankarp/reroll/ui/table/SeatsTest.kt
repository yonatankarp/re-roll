package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.HeroInTheMaking
import com.yonatankarp.reroll.ui.fixtures.WREN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

// Ash, hurt to 9 of their 12 hit points, travels with Wren, unhurt at 7 of 7: each sits in a seat with a bar of what they
// have left, Ash's their own.
@OptIn(ExperimentalTestApi::class)
class SeatsTest {
    private fun ComposeUiTest.seat(party: List<Sheet> = listOf(ASH, WREN), fallen: Boolean = false) =
        setContent { BookTheme(still = true) { Seats(party, fallen, emptyMap(), compact = false) } }

    private fun ComposeUiTest.read(description: String): Int = onAllNodesWithContentDescription(description).fetchSemanticsNodes().size

    private fun ComposeUiTest.bars(tag: String): List<SemanticsNodeInteraction> {
        val count = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
        return (0 until count).map { onAllNodesWithTag(tag, useUnmergedTree = true)[it] }
    }

    private fun SemanticsNodeInteraction.width(): Float = fetchSemanticsNode().size.width.toFloat()

    // The colour in the middle of a bar's filled part.
    private fun SemanticsNodeInteraction.middle(): Color = captureToImage().toPixelMap().let { it[it.width / 2, it.height / 2] }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE

    @Test
    fun `the player's seat is read out as theirs with their hit points, a companion's without`() = inADesktopWindow {
        // Given
        seat()
        val expected = listOf(1, 1)

        // When
        val actual = listOf(read("Ash, you, HP 9/12"), read("Wren, HP 7/7"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the player's hero has fallen their seat says so, and a companion's does not`() = inADesktopWindow {
        // Given
        seat(fallen = true)
        val expected = listOf(1, 1)

        // When
        val actual = listOf(read("Ash, you, Fallen"), read("Wren, HP 7/7"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each bar is filled as far as the hit points left go, wren seated left of ash`() = inADesktopWindow {
        // Given
        seat()
        val expected = listOf(100, 75)

        // When
        val actual = bars(SEAT_BAR_LEFT).zip(bars(SEAT_BAR)) { left, whole -> (left.width() / whole.width() * PERCENT).roundToInt() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's bar is gilt and a companion's ink, neither in the red of danger`() = inADesktopWindow {
        // Given
        seat()
        val expected = listOf(true to false, true to false)

        // When
        val (wren, ash) = bars(SEAT_BAR_LEFT).map { it.middle() }
        val actual = listOf(ash.near(Scheme.Light.gilt) to ash.near(Scheme.Light.danger), wren.near(Scheme.Light.ink) to wren.near(Scheme.Light.danger))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a seat whose sheet tells no hit points left has no bar`() = inADesktopWindow {
        // Given
        seat(listOf(Sheet(ASH.actor, ASH.title, ASH.subtitle, ASH.summary, ASH.tags)))
        val expected = 0

        // When
        val actual = bars(SEAT_BAR).size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the party sits at the story page's foot`() = onAPhone {
        // Given
        setContent { aPlay(theOldRoadOn(Page.of(aWalkOnTheOldRoad())), WidthClass.Phone) }
        val expected = listOf(1, 1)

        // When
        val actual = listOf(read("Ash, you, HP 9/12"), read("Wren, HP 7/7"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone no seat sits at the page's foot while a level's pick is made`() = onAPhone {
        // Given
        val levelling = HeroInTheMaking("level-up-skill", walk = aWalkOnTheOldRoad(party = listOf(ASH, WREN)))
        setContent { aPlay(theOldRoadOn(Page.of(levelling)), WidthClass.Phone) }
        val expected = 0

        // When
        val actual = read("Ash, you, HP 9/12")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone no seat sits at the page's foot while a hero is made`() = onAPhone {
        // Given
        val making = HeroInTheMaking("creation-species", walk = aWalkOnTheOldRoad(party = listOf(ASH, WREN)))
        setContent { aPlay(theOldRoadOn(Page.of(making)), WidthClass.Phone) }
        val expected = 0

        // When
        val actual = read("Ash, you, HP 9/12")

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val PERCENT = 100f

        /** How near a pixel's channels are to a colour to be it, antialiasing aside. */
        const val CLOSE = 0.06f
    }
}
