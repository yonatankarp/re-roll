package com.yonatankarp.reroll.ui.board

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkInTheFight
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.table.CHOICE_ROW
import com.yonatankarp.reroll.ui.table.Page
import kotlin.test.Test
import kotlin.test.assertEquals

// The board of the fight on the road in its second round, as the old game recorded it from u8a, with one moment played
// over it that no shipped fight brings about: Tobin healed, the chief resisting being shoved, a dragon's legendary doings
// standing in on the chief, a lair acting, the party surprised and the fight lost or broken off.
@OptIn(ExperimentalTestApi::class)
class BoardMomentsTest {
    private val readOut = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion) and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)

    private fun ComposeUiTest.playing(cue: Cue) {
        mainClock.autoAdvance = false
        setContent { aPlay(theOldRoadOn(Page.of(aWalkInTheFight("combat-round-two"))).copy(cues = listOf(cue))) }
    }

    private fun ComposeUiTest.said(): String = onNode(readOut).fetchSemanticsNode().config[SemanticsProperties.ContentDescription].single()

    // A fight row's odds, such as "+5", are words of the actions, not of the board.
    private fun ComposeUiTest.shown(text: String): Int = onAllNodes(hasText(text) and !hasTestTag(CHOICE_ROW)).fetchSemanticsNodes().size

    @Test
    fun `a heal shows the points regained over the one healed`() = inADesktopWindow {
        // Given
        playing(TOBIN_HEALED)
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("+5")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal is read out in the systems words`() = inADesktopWindow {
        // Given
        playing(TOBIN_HEALED)
        val expected = TOBIN_HEALED.said

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save resisted shows what was resisted over the one who resisted it`() = inADesktopWindow {
        // Given
        playing(Cue.Resisted(THE_CHIEF, "Topple", "Goblin Chief resists Topple."))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("$RESISTS Topple")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a legendary action shows its name over the one taking it`() = inADesktopWindow {
        // Given
        playing(Cue.Legendary(THE_CHIEF, "Tail Attack", "The chief lashes out."))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("Tail Attack")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `legendary resistance shows how many uses are left`() = inADesktopWindow {
        // Given
        playing(Cue.LegendaryResistance(THE_CHIEF, 2, "The chief shrugs it off."))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("$LEGENDARY_RESISTANCE (2 left)")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair action is told across the board`() = inADesktopWindow {
        // Given
        playing(Cue.Lair("Tremor", "The ground shakes."))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown("$LAIR_ACTION: Tremor")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party surprised is told after the call for initiative`() = inADesktopWindow {
        // Given
        playing(Cue.Began(Cue.Surprised.Party))
        val expected = 1

        // When
        mainClock.advanceTimeBy(SURPRISE_TOLD)
        val actual = shown(SURPRISED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the foes surprised are read out with the call for initiative`() = inADesktopWindow {
        // Given
        playing(Cue.Began(Cue.Surprised.Foes))
        val expected = "$ROLL_FOR_INITIATIVE $CAUGHT_BY_SURPRISE"

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = said()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight lost is told across the board`() = inADesktopWindow {
        // Given
        playing(Cue.Ended(Cue.Outcome.Defeat))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown(DEFEAT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight neither won nor lost is told as over`() = inADesktopWindow {
        // Given
        playing(Cue.Ended(Cue.Outcome.Over))
        val expected = 1

        // When
        mainClock.advanceTimeBy(A_MOMENT)
        val actual = shown(THE_FIGHT_IS_OVER)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val THE_CHIEF = ActorId("rearguard:chief-1")
        val TOBIN_HEALED = Cue.Healed(ActorId("companion-1"), 5, "Tobin regains 5 hit points.")

        /** Room for the frames the board waits on as the page comes, in milliseconds. */
        const val A_MOMENT = 250L

        /** Into the second half of a start with a side surprised, twice the banner's 1100ms, in milliseconds. */
        const val SURPRISE_TOLD = 1100L + 300L
    }
}
