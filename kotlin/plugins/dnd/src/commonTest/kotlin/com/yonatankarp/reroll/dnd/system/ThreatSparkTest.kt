package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// Divine Spark's sparks at foes count toward a cleric's threat while it has a use of Channel Divinity left: 1d8 plus 3
// on a failed Constitution save against 13, half on a success. The level 2 cleric pregen with its level 1 slots spent
// (so Sacred Flame, 1d8 on a failed Dexterity save, is its best otherwise) on 5,5, a goblin warrior (+0 to Constitution
// saves, +2 to Dexterity) beside it on 5,4.

private fun theClericBesideAGoblin(spent: Actor.Spent = slotsSpent(1 to 3), budget: Actor.Budget = Actor.Budget.Whole): DndState =
    anArena(theClericAt(2, spent = spent, budget = budget) to Square(5, 5), aGoblin() to Square(5, 4))

class ThreatSparkTest {
    @Test
    fun `with both uses left the cleric's threat is a spark's`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = 6.0

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use left it still is`() {
        // Given
        val fight = theClericBesideAGoblin(slotsSpent(1 to 3).plus(CHANNEL_DIVINITY_POOL, 1))
        val expected = 6.0

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent it is sacred flame's`() {
        // Given
        val fight = theClericBesideAGoblin(slotsSpent(1 to 3).plus(CHANNEL_DIVINITY_POOL, 2))
        val expected = 2.25

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent this turn the spark still counts`() {
        // Given
        val fight = theClericBesideAGoblin(budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val expected = 6.0

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `reckoned with only what costs nothing it is sacred flame's, as a spark spends a use`() {
        // Given
        val fight = theClericBesideAGoblin()
        val expected = 2.25

        // When
        val actual = fight.threat(fight.actors.getValue(checkNotNull(fight.combat).current), JUDGE_RULEBOOK, Reckoning.Free)

        // Then
        assertEquals(expected, actual)
    }
}
