package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A beast that bites for 1d4 Piercing, or 2d4 on the moment its stat block prints: the hunter against a Bloodied
// target, the pouncer with Advantage. The beast on 5,4, its turn, beside the fighter (Armor Class 19, 12 Hit Points,
// Bloodied at 6 or fewer) on 5,5; a d20 of 18 hits.

private val BEAST = ActorId("beast")

private fun theBeastBeside(beast: ContentId, player: Actor): DndState =
    anArena(fighter(BEAST, Actor.Side.Enemy, hp = 14, statBlock = beast) to Square(5, 4), player to Square(5, 5))

// The damage the beast's Bites deal on its turn, the dice showing [faces] in turn.
private fun DndState.bitesFor(vararg faces: Int): List<Int> =
    played(requireNotNull(ARENA_RULES.nextDecision(this)).answered(Option.Id("monster:0|player")), *faces).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>().map { it.amount }

class OccasionalDamageTest {
    @Test
    fun `the hunter bites an unhurt fighter for its printed die`() {
        // Given
        val expected = listOf(3)

        // When
        val actual = theBeastBeside(A_HUNTER, thePlayer(SRD_FIGHTER)).bitesFor(18, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hunter bites a fighter one hit point above half for its printed die`() {
        // Given
        val expected = listOf(3)

        // When
        val actual = theBeastBeside(A_HUNTER, thePlayer(SRD_FIGHTER, hp = 7)).bitesFor(18, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hunter bites a fighter at half its hit points for its two dice`() {
        // Given
        val expected = listOf(7)

        // When
        val actual = theBeastBeside(A_HUNTER, thePlayer(SRD_FIGHTER, hp = 6)).bitesFor(18, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pouncer bites a standing fighter for its printed die`() {
        // Given
        val expected = listOf(3)

        // When
        val actual = theBeastBeside(A_POUNCER, thePlayer(SRD_FIGHTER)).bitesFor(18, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pouncer bites a prone fighter beside it with advantage for its two dice`() {
        // Given
        val expected = listOf(7)

        // When
        val prone = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Prone, by = BEAST)))
        val actual = theBeastBeside(A_POUNCER, prone).bitesFor(18, 2, 3, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the pouncer bites a bloodied fighter it has no advantage on for its printed die`() {
        // Given
        val expected = listOf(3)

        // When
        val actual = theBeastBeside(A_POUNCER, thePlayer(SRD_FIGHTER, hp = 6)).bitesFor(18, 3, 4)

        // Then
        assertEquals(expected, actual)
    }
}
