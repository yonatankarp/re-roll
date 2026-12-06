package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.system.GOBLIN
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The turn passing in a fight: to the next in the order who is neither dead nor Stable, into a new round when it comes
// round, and the one whose turn it now is with its whole turn to spend.

private val PLAYER = ActorId.PLAYER
private val FIRST_GOBLIN = ActorId("goblin-1")
private val SECOND_GOBLIN = ActorId("goblin-2")

/** Whose turn it is once the turn has passed in [fight], and in which round. */
private fun passed(fight: DndState): Pair<ActorId?, Int?> =
    fight.after(DndEvent.TurnAdvanced).combat.let { it?.current to it?.round }

class TurnAdvancedTest {
    @Test
    fun `the turn passes to the next in the order`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(FIRST_GOBLIN), goblin(SECOND_GOBLIN))
        val expected = FIRST_GOBLIN to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead foe's turn is passed over`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(SECOND_GOBLIN))
        val expected = SECOND_GOBLIN to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable ally's turn is passed over`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, successes = 3), goblin())
        val expected = GOBLIN to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally still has its turn`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, successes = 1, failures = 1), goblin())
        val expected = ALLY to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally dead of three failures is passed over`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0, failures = 3), goblin())
        val expected = GOBLIN to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe dead of exhaustion is passed over whatever its hit points`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(FIRST_GOBLIN, exhaustion = 6), goblin(SECOND_GOBLIN))
        val expected = SECOND_GOBLIN to 1

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last turn of a round passes to the first of the next`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), index = 1)
        val expected = PLAYER to 2

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `passing over the dead at the top of the order still starts the next round`() {
        // Given
        val fight = aFight(goblin(FIRST_GOBLIN, hp = 0), fighter(PLAYER), goblin(SECOND_GOBLIN), index = 2, round = 3)
        val expected = PLAYER to 4

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with everyone else dead the turn comes back round to the one whose turn it was`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(FIRST_GOBLIN, hp = 0), goblin(SECOND_GOBLIN, hp = 0))
        val expected = PLAYER to 2

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with everyone dead the turn goes once round and stops where it was`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, failures = 3), goblin(hp = 0))
        val expected = PLAYER to 2

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whoever's turn comes has its whole turn again and no marks of the last`() {
        // Given
        val spent = Actor.Budget(action = false, bonusAction = false, reaction = false)
        val marks = listOf(Actor.TurnMark.of("attack"))
        val fight = aFight(fighter(PLAYER, budget = spent, usedThisTurn = marks), goblin(budget = spent), index = 1)
        val expected = Actor.Budget.Whole to emptyList<Actor.TurnMark>()

        // When
        val player = fight.after(DndEvent.TurnAdvanced).actors.getValue(PLAYER)
        val actual = player.budget to player.usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the one whose turn ended keeps what it spent`() {
        // Given
        val spent = Actor.Budget(action = false, bonusAction = true, reaction = false)
        val fight = aFight(fighter(PLAYER), goblin(budget = spent), index = 1)
        val expected = spent

        // When
        val actual = fight.after(DndEvent.TurnAdvanced).actors.getValue(GOBLIN).budget

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passing outside a fight changes nothing`() {
        // Given
        val expected = DndState(listOf(fighter(PLAYER), goblin()), Coins.of(250), Difficulty.Hard)

        // When
        val actual = expected.after(DndEvent.TurnAdvanced)

        // Then
        assertEquals(expected, actual)
    }
}
