package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a saved log may have stacked in a fight between the fighter and a goblin: an attack roll or a burst aims at a
// creature in the run, and one naming a creature nobody fields cannot have been made.

private val PLAYER = ActorId.PLAYER
private val THE_GOBLIN = ActorId("the-goblin")

/** A creature no one in the fight is. */
private val NOBODY = ActorId("nobody")

/** Part of the goblin's id. */
private val THE_GOBLINS_START = ActorId("the-gob")

/** The goblin's id run on. */
private val ANOTHER_GOBLIN = ActorId("the-goblin-2")

/** The fighter's id in other letters. */
private val THE_FIGHTER_IN_CAPITALS = ActorId("Player")

/** The fighter's id with a space before it. */
private val THE_FIGHTER_SPACED = ActorId(" player")

/** The goblin's first printed action. */
private val ITS_FIRST_ACTION = KnownAction.Id.Printed(0)

private val SEVEN_COLD = mapOf(DamageType.Cold to 7)

/** The goblin on 5,4, then the fighter on 5,10. */
private fun theFight(): DndState = anArena(aGoblin(THE_GOBLIN) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 10))

private fun theGoblinsAttackAt(target: ActorId) = DndFrame.AttackRoll(THE_GOBLIN, ITS_FIRST_ACTION, target)

private fun theGoblinsBurstAt(target: ActorId) =
    DndFrame.Burst(THE_GOBLIN, ITS_FIRST_ACTION, target, SEVEN_COLD, listOf(PLAYER), emptyList())

class FrameStandingTest {
    @Test
    fun `an attack roll at the fighter stands`() {
        // Given
        val expected = true

        // When
        val actual = ARENA_RULES.stands(theGoblinsAttackAt(PLAYER), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll at a creature not in the fight does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsAttackAt(NOBODY), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst round the fighter stands`() {
        // Given
        val expected = true

        // When
        val actual = ARENA_RULES.stands(theGoblinsBurstAt(PLAYER), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst round a creature not in the fight does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsBurstAt(NOBODY), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a frame that aims at no one stands whoever it names`() {
        // Given
        val expected = true

        // When
        val actual = ARENA_RULES.stands(DndFrame.Stay(NOBODY), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll at part of the goblin's id does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsAttackAt(THE_GOBLINS_START), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack roll at an id that runs on from the goblin's does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsAttackAt(ANOTHER_GOBLIN), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst round the fighter's id in other letters does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsBurstAt(THE_FIGHTER_IN_CAPITALS), theFight())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst round the fighter's id with a space before it does not stand`() {
        // Given
        val expected = false

        // When
        val actual = ARENA_RULES.stands(theGoblinsBurstAt(THE_FIGHTER_SPACED), theFight())

        // Then
        assertEquals(expected, actual)
    }
}
