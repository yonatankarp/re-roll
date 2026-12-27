package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.noHealingFrom
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Lay On Hands in a fight: as a Bonus Action, a creature the paladin touches regains as many Hit Points as it has
// room for, up to what the pool has left, each spent from the pool; or, for 5 from the pool, its Poisoned condition
// ends and it regains nothing. A level 3 paladin's pool holds 15. The ally beside it has a Hit Point maximum of 12.

private val PLAYER = ActorId.PLAYER

private val BONUS_ACTION_USED = Occurrence.Own(DndEvent.BudgetSpent(PLAYER, Actor.Budget.Part.BonusAction))

private fun spent(amount: Int) = Occurrence.Own(DndEvent.ResourceSpent(PLAYER, Actor.Resource.of("lay-on-hands"), amount))

private fun healed(amount: Int, target: ActorId = ALLY) = Occurrence.Own(DndEvent.Healed(target, amount))

private fun poisoned() = given(Condition.Poisoned, by = GOBLIN)

class LayOnHandsTest {
    @Test
    fun `lay on hands takes the bonus action and heals the room the target has`() {
        // Given
        val fight = thePaladinBeside(anAlly(hp = 4))
        val expected = listOf(BONUS_ACTION_USED, spent(8), healed(8))

        // When
        val actual = fight.running(usingLayOnHands(0), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lay on hands heals no more than the pool has left`() {
        // Given
        val fight = thePaladinBeside(anAlly(hp = 4), thePaladin(spent = 12))
        val expected = listOf(BONUS_ACTION_USED, spent(3), healed(3))

        // When
        val actual = fight.running(usingLayOnHands(0), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lay on hands spends nothing on a creature that cannot regain hit points`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, hp = 4, effects = listOf(noHealingFrom(caster = GOBLIN))))
        val expected = listOf(BONUS_ACTION_USED)

        // When
        val actual = fight.running(usingLayOnHands(0), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally regains its room from 0`() {
        // Given
        val fight = thePaladinBeside(anAlly(hp = 0))
        val expected = listOf(BONUS_ACTION_USED, spent(12), healed(12))

        // When
        val actual = fight.running(usingLayOnHands(0), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the paladin can lay on hands on itself and the ally beside it`() {
        // Given
        val fight = thePaladinBeside(anAlly(hp = 4))
        val expected = listOf(layingOnHands(0, PLAYER), layingOnHands(0, ALLY))

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no healing is offered once the pool is empty`() {
        // Given
        val fight = thePaladinBeside(anAlly(hp = 4), thePaladin(spent = 15))
        val expected = emptyList<String>()

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is offered once the bonus action is spent`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, effects = listOf(poisoned())), thePaladin(budget = Actor.Budget(true, false, true)))
        val expected = emptyList<String>()

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing poisoned spends 5 and restores no hit points`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, hp = 4, effects = listOf(poisoned())))
        val expected = listOf(BONUS_ACTION_USED, spent(5), Occurrence.Own(DndEvent.ConditionRemoved(ALLY, Condition.Poisoned)))

        // When
        val actual = fight.running(usingLayOnHands(1), rules = ARENA_RULES).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing poisoned is offered only at a poisoned creature`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, effects = listOf(poisoned())))
        val expected = listOf(layingOnHands(0, PLAYER), layingOnHands(0, ALLY), layingOnHands(1, ALLY))

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing poisoned needs 5 left in the pool`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, effects = listOf(poisoned())), thePaladin(spent = 11))
        val expected = listOf(layingOnHands(0, PLAYER), layingOnHands(0, ALLY))

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `removing poisoned is offered with exactly 5 left`() {
        // Given
        val fight = thePaladinBeside(fighter(ALLY, effects = listOf(poisoned())), thePaladin(spent = 10))
        val expected = listOf(layingOnHands(0, PLAYER), layingOnHands(0, ALLY), layingOnHands(1, ALLY))

        // When
        val actual = layingOnHandsOffered(fight)

        // Then
        assertEquals(expected, actual)
    }
}
