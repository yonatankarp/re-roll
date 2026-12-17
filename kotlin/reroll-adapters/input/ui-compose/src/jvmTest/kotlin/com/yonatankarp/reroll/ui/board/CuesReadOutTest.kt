package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The board of the fight on the road in its second round, as the old game recorded it from u8a, with one moment played
// over it that a screen reader reads out as it plays, though the board draws it on the tokens themselves: a spell cast,
// the turn passing, a step; and the start of a fight with the party surprised, where the system asks for less motion.
@OptIn(ExperimentalTestApi::class)
class CuesReadOutTest {
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun ComposeUiTest.playing(cue: Cue, still: Boolean = false) {
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-round-two"))).copy(cues = listOf(cue)), still = still) }
    }

    private fun ComposeUiTest.said(): String = onNode(readOut).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    @Test
    fun `a spell cast is read out in the systems words`() = inADesktopWindow {
        // Given
        val cast = Cue.Cast(BRAM, "Bram casts Guiding Bolt.")
        playing(cast)
        val expected = cast.said

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast with no words of the systems is read out by the casters name`() = inADesktopWindow {
        // Given
        playing(Cue.Cast(BRAM))
        val expected = "Bram $CASTS"

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passing is read out by whose turn it is now`() = inADesktopWindow {
        // Given
        playing(Cue.Turned(TOBIN))
        val expected = "Tobin$TURNS"

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step is read out by who moves`() = inADesktopWindow {
        // Given
        playing(Cue.Moved(THE_CHIEF, Combat.Square(9, 7)))
        val expected = "Goblin Chief $MOVES"

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with less motion a surprise is drawn with the call for initiative`() = inADesktopWindow {
        // Given
        playing(Cue.Began(Cue.Surprised.Party), still = true)
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = onAllNodesWithText("$ROLL_FOR_INITIATIVE\n$SURPRISED").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val BRAM = ActorId("companion-2")
        val TOBIN = ActorId("companion-1")
        val THE_CHIEF = ActorId("rearguard:chief-1")
        const val A_MOMENT = 100L
    }
}
