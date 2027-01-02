package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// When Reckless Attack is over, or never comes to be: as the barbarian's next turn starts, one passed over while it is
// Stable too; and as the turn it was decided on ends with no attack roll made, before the Legendary Actions taken then.

private val PLAYER = ActorId.PLAYER

/** The barbarian that attacked recklessly, made Stable at 0, its next turn passed over and healed after, on the goblin's turn. */
private fun aBarbarianHealedAfterTheTurnItMissed(): DndState {
    val fight = aGoblinBesideTheRecklessBarbarian(aRecklessBarbarian(RECKLESS, FIRST_ATTACK_ROLLED).copy(hp = 0)).onTurnOf(GOBLIN)
    return fight.after(DndEvent.Stabilized(PLAYER), DndEvent.TurnAdvanced, DndEvent.Healed(PLAYER, 5))
}

/**
 * The barbarian with [marks] of its turn on 4,4, and a drake beside it, charmed by it, whose pounce after that turn walks
 * to the ally on 5,8 and provokes the barbarian.
 */
private fun aDrakeAboutToWalkAway(vararg marks: Actor.TurnMark): DndState = anArena(
    aRecklessBarbarian(*marks) to Square(4, 4),
    aDrake(statBlock = POUNCING_DRAKE, effects = listOf(given(Condition.Charmed, by = PLAYER))) to Square(5, 4),
    anAlly() to Square(5, 8),
)

/** The d20s of the player's own attack roll among what the end of its turn brings: the one kept, and the one set aside. */
private fun DndState.theOpportunityAttackAfterItsTurn(vararg faces: Int): Pair<Int, Int?> =
    played(DndFrame.FinishTurn, *faces, rules = LEGENDARY_RULES).events
        .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.RollReported }
        .single { it.actor == PLAYER }
        .let { it.natural.value to it.setAside?.value }

class RecklessOverTest {
    @Test
    fun `an attack on a barbarian whose next turn was passed over has no advantage`() {
        // Given
        val fight = aBarbarianHealedAfterTheTurnItMissed()
        val expected = listOf(2)

        // When
        val actual = attacked(fight, GOBLIN, SCIMITAR, PLAYER, 2, 3).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian whose next turn was passed over has no advantage on another's turn`() {
        // Given
        val fight = aBarbarianHealedAfterTheTurnItMissed()
        val expected = listOf(2)

        // When
        val actual = attacked(fight, PLAYER, LONGSWORD, GOBLIN, 2, 3).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that decided and never attacked has no advantage once its turn is over`() {
        // Given: 2 on the barbarian's one d20, then 2 on the drake's Rend
        val expected = 2 to null

        // When
        val actual = aDrakeAboutToWalkAway(RECKLESS).theOpportunityAttackAfterItsTurn(2, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian that attacked recklessly keeps its advantage once its turn is over`() {
        // Given: 2 and 3 on the barbarian's two d20s, then 2 on the drake's Rend
        val expected = 3 to 2

        // When
        val actual = aDrakeAboutToWalkAway(RECKLESS, FIRST_ATTACK_ROLLED).theOpportunityAttackAfterItsTurn(2, 3, 2)

        // Then
        assertEquals(expected, actual)
    }
}
