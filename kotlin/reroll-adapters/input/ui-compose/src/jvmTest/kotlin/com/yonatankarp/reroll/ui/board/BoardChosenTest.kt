package com.yonatankarp.reroll.ui.board

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theDartsAtTheChief
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard Corin Vale's darts of Magic Missile aimed at the goblin chief, as the old game recorded them, with the chief
// chosen more or fewer times: the board rings a fighter chosen and marks how many times where it is more than once.
@OptIn(ExperimentalTestApi::class)
class BoardChosenTest {
    @Test
    fun `the chief chosen once is drawn ringed where not chosen he is not`() = inADesktopWindow {
        // Given
        var times by mutableIntStateOf(0)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-picked", theDartsAtTheChief(times))))) }
        val expected = true

        // When
        val unchosen = theBoardDrawn()
        times = 1
        val chosenOnce = theBoardDrawn()
        val actual = unchosen != chosenOnce

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief chosen three times is drawn with how many where chosen once he is not`() = inADesktopWindow {
        // Given
        var times by mutableIntStateOf(1)
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-picked", theDartsAtTheChief(times))))) }
        val expected = true

        // When
        val chosenOnce = theBoardDrawn()
        times = 3
        val chosenThrice = theBoardDrawn()
        val actual = chosenOnce != chosenThrice

        // Then
        assertEquals(expected, actual)
    }

    /** Every pixel of the board as it is drawn now, in order. */
    private fun ComposeUiTest.theBoardDrawn(): List<Int> {
        waitForIdle()
        return onNodeWithTag(BOARD).captureToImage().toPixelMap().buffer.toList()
    }
}
