package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.conditioned
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight's end, folded: only the party stays, each with its whole turn, no effect and no Death Saving Throws counted,
// the downed up at 1 Hit Point and the dead as they were.

private val PLAYER = ActorId.PLAYER
private val STABLE = ActorId("stable")
private val UP = ActorId("up")
private val FALLEN = ActorId("fallen")

private fun DndState.ended() = after(DndEvent.CombatEnded)

class FightEndFoldTest {
    @Test
    fun `the monsters leave and the fight is over`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(hp = 0))
        val expected = DndState(listOf(fighter(PLAYER)), foughtSinceSceneStep = true)

        // When
        val actual = fight.ended()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying party member gets up at 1 hit point with its turn whole and nothing on it`() {
        // Given
        val dying = fighter(
            PLAYER, hp = 0, successes = 2, failures = 1, effects = listOf(conditioned(Condition.Poisoned)),
            budget = Actor.Budget(action = false, bonusAction = false, reaction = true),
            usedThisTurn = listOf(Actor.TurnMark.of("attack")),
        )
        val expected = fighter(PLAYER, hp = 1)

        // When
        val actual = aFight(dying, goblin()).ended().actors.getValue(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable party member gets up at 1 hit point`() {
        // Given
        val expected = fighter(STABLE, hp = 1)

        // When
        val fight = aFight(fighter(PLAYER), fighter(STABLE, hp = 0, successes = 3), goblin())
        val actual = fight.ended().actors.getValue(STABLE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member dead of three failures stays dead`() {
        // Given
        val expected = fighter(ALLY, hp = 0, failures = 3)

        // When
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, failures = 3), goblin())
        val actual = fight.ended().actors.getValue(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member still up keeps its hit points`() {
        // Given
        val expected = fighter(UP, hp = 7)

        // When
        val actual = aFight(fighter(PLAYER), fighter(UP, hp = 7), goblin()).ended().actors.getValue(UP)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of a fight keeps the purse and the difficulty`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin())
        val rich = DndState(fight.actors.values.toList(), Coins.of(500), Difficulty.Hard, fight.combat)
        val expected = DndState(listOf(fighter(PLAYER)), Coins.of(500), Difficulty.Hard, foughtSinceSceneStep = true)

        // When
        val actual = rich.ended()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party member dead before the fight began loses at its end what does not outlast it`() {
        // Given
        val fallen = fighter(FALLEN, hp = 0, failures = 3, effects = listOf(conditioned(Condition.Poisoned)))
        val fight = aFight(fighter(PLAYER), goblin()).let { DndState(it.actors.values.toList() + fallen, combat = it.combat) }
        val expected = fighter(FALLEN, hp = 0, failures = 3)

        // When
        val actual = fight.ended().actors.getValue(FALLEN)

        // Then
        assertEquals(expected, actual)
    }
}
