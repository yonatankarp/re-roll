package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROADS_CREDITS
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.begunAt
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.openAbout
import com.yonatankarp.reroll.ui.fixtures.settled
import kotlin.test.Test
import kotlin.test.assertEquals

// About, in the bar's Menu, during a run: the credit the run's content asks to be given, under its own heading, before
// the game's own credits; off a run, none.
@OptIn(ExperimentalTestApi::class)
class AboutContentTest {
    @Test
    fun `during a run about gives each line of credit its content asks for under its own heading`() = inADesktopWindow {
        // Given
        begunAt(aWalkOnTheOldRoad().copy(credits = THE_OLD_ROADS_CREDITS))
        val expected = listOf(CONTENT) + THE_OLD_ROADS_CREDITS_AS_DRAWN

        // When
        openAbout()
        settled()
        val actual = expected.filter { onAllNodesWithText(it).fetchSemanticsNodes().size == 1 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `during a run whose content asks no credit about gives no heading for it`() = inADesktopWindow {
        // Given
        begunAt(aWalkOnTheOldRoad())
        val expected = 0

        // When
        openAbout()
        settled()
        val actual = onAllNodesWithText(CONTENT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `off a run about gives no content's credit`() = inADesktopWindow {
        // Given
        setContent { TheGame(aShelfOf(THE_OLD_ROAD)) }
        val expected = 0

        // When
        openAbout()
        settled()
        val actual = onAllNodesWithText(CONTENT).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The old road's credits as About draws them, each address shown as its site's name. */
        val THE_OLD_ROADS_CREDITS_AS_DRAWN = listOf(
            "The old road's rules draw on the Lantern Codex by Imaginary Press, under the Creative Commons Attribution 4.0 licence.",
            "“A Road at Dusk” by Ben Hollow (public domain), example.org; cropped, WebP",
            "“The Mere at Noon” by Cy Fenn (CC BY 3.0), example.org",
        )
    }
}
