package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The second round of the fight on the road, recorded from u8a: Tobin swings his battleaxe at the Goblin Chief, and it
// lands for 9 slashing damage rolled on 1d8+3. Each cue played alone over the board as it stood before the round.
@OptIn(ExperimentalTestApi::class)
class AttackCuesTest {
    private val roundTwo = RecordedView.of("combat-round-two").cues
    private val tobinsBlow = roundTwo.filterIsInstance<Cue.Rolled>().single { it.attack?.name == "Battleaxe" }
    private val theWound = roundTwo.filterIsInstance<Cue.Hurt>().single()

    private fun ComposeUiTest.playing(cue: Cue, width: WidthClass = WidthClass.Desktop) {
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-struck"))).copy(cues = listOf(cue)), width = width) }
    }

    private fun ComposeUiTest.shown(text: String): Int = onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun `an attack is told across the board by who attacks whom with what`() = inADesktopWindow {
        // Given
        playing(tobinsBlow)
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("Tobin $ATTACKS Goblin Chief $WITH Battleaxe")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow shows the dice the attack rolled for it and what they came to`() = inADesktopWindow {
        // Given
        playing(theWound)
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("1d8+3 = 9")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blow of no attack shows no dice`() = inADesktopWindow {
        // Given
        playing(theWound.copy(dice = null))
        val expected = 0

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("1d8+3 = 9")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone the attack is told clear of the zoom buttons in the boards top corner`() = onAPhone {
        // Given
        playing(tobinsBlow, WidthClass.Phone)
        val expected = false

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val told = onNodeWithText("Tobin $ATTACKS Goblin Chief $WITH Battleaxe").fetchSemanticsNode().boundsInRoot
        val fit = onNodeWithContentDescription(FIT).fetchSemanticsNode().boundsInRoot
        val actual = told.overlaps(fit)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val A_MOMENT = 250L
    }
}
