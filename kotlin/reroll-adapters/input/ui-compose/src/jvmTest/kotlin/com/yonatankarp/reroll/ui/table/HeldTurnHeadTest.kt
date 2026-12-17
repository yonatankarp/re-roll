package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.ui.fixtures.RecordedView
import com.yonatankarp.reroll.ui.fixtures.THE_ANSWER_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkFrom
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// The second round of the fight on the road, recorded from u8a: the wizard passed the turn with the action spent on the
// dagger; Bram, Tobin and Wren take their turns, then the chief, and the turn comes back to the wizard. The head of the
// actions follows the board held while the round's cues play.
@OptIn(ExperimentalTestApi::class)
class HeldTurnHeadTest {
    private val struck = RecordedView.of("combat-struck").combat
    private val roundTwo = RecordedView.of("combat-round-two")
    private val theRound = theOldRoadOn(Page.of(aWalkFrom("combat-struck", "combat-round-two").walkedTo(THE_ANSWER_TAKEN)))
        .copy(cues = roundTwo.cues, held = struck)

    private fun turnPassedTo(fighter: ActorId): Int = roundTwo.cues.indexOfFirst { it is Cue.Turned && it.fighter == fighter }

    @Test
    fun `before the round plays the head tells the wizards turn with the dagger's action spent`() {
        // Given
        val expected = struck.turn

        // When
        val actual = theRound.turnLeft

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `as the turn passes to bram the head names him`() {
        // Given
        val screen = theRound.copy(playing = turnPassedTo(BRAM))
        val expected = BRAM

        // When
        val actual = screen.acting?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while it is brams turn the head tells nothing of what a turn has left`() {
        // Given
        val screen = theRound.copy(playing = turnPassedTo(BRAM))
        val expected: Combat.Turn? = null

        // When
        val actual = screen.turnLeft

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the turn comes back to the wizard the head tells the new turn`() {
        // Given
        val screen = theRound.copy(playing = turnPassedTo(ActorId.PLAYER))
        val expected = roundTwo.combat.turn

        // When
        val actual = screen.turnLeft

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while the players dice are on the table the head stands before the round`() {
        // Given
        val screen = theRound.copy(playing = turnPassedTo(BRAM), thrown = listOf(RecordedView.of("combat-struck").cues.filterIsInstance<Cue.Rolled>().first().roll))
        val expected = ActorId.PLAYER

        // When
        val actual = screen.acting?.id

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the head drawn while bram acts names him though the choices are the wizards`() = inADesktopWindow {
        // Given
        setContent { aPlay(theRound.copy(playing = turnPassedTo(BRAM))) }
        val expected = 1

        // When
        val actual = onAllNodesWithText("Bram$TURN").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shot that ends the fight leaves no turn to head the next pages choices while the fight is held`() {
        // Given
        val theShot = RecordedView.of("combat-won").cues
        val theEnd = theOldRoadOn(Page.of(aWalkFrom("combat-round-two", "combat-won").walkedTo(THE_ANSWER_TAKEN)))
            .copy(cues = theShot, held = roundTwo.combat, playing = 0)
        val expected: Combat.Fighter? = null

        // When
        val actual = theEnd.acting

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val BRAM = ActorId("companion-2")
    }
}
