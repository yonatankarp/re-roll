package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Moving in and out of deep water on a strip of squares (W deep water, . the shore): with a Swim Speed a creature swims
// at the cost it walks, by its Swim Speed in the water and its walking speed on the shore, what it has moved counting
// against both; without one each foot swum costs a foot more.
class SwimmingTest {
    @Test
    fun `a hunter shark swims forty feet of deep water and walks onto none of the shore past it`() {
        // Given
        val fight = aStripFight("WWWWWWWWW..", aHunterShark(), at = 0)
        val expected = listOf("1/5", "2/10", "3/15", "4/20", "5/25", "6/30", "7/35", "8/40")

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hunter shark beside the shore walks onto it no farther than its five foot walk`() {
        // Given
        val fight = aStripFight("WWW...", aHunterShark(), at = 2)
        val expected = listOf("0/10", "1/5", "3/5")

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hunter shark that has dashed swims its swim speed again`() {
        // Given
        val fight = aStripFight("W".repeat(12), aHunterShark(dashed = true), at = 0)
        val expected = (1..11).map { "$it/${it * 5}" }

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion takes five feet a level from a hunter shark's swim speed`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark(exhausted = 1), at = 0)
        val expected = (1..7).map { "$it/${it * 5}" }

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hunter shark that has swum takes it from what it can still swim`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark(), at = 0, moved = 25)
        val expected = 15

        // When
        val actual = fight.actors.getValue(SHARK).feetLeft(fight, SWIM_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with no swim speed swims deep water at double the cost`() {
        // Given
        val fight = aStripFight(".WWWW", aSwimmingFighter(), at = 0)
        val expected = listOf("1/10", "2/20", "3/30")

        // When
        val actual = fight.swimsOf(ActorId.PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with a swim speed swims deep water at the cost it walks`() {
        // Given
        val fight = aStripFight(".WWWWWWW", aSwimmingFighter(A_SWIMMING_FIGHTER), at = 0)
        val expected = listOf("1/5", "2/10", "3/15", "4/20", "5/25", "6/30")

        // When
        val actual = fight.swimsOf(ActorId.PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hunter shark that has swum past its walking speed still swims what is left of its swim speed`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark(), at = 0, moved = 25)
        val expected = listOf("1/5", "2/10", "3/15")

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a slowed hunter shark swims ten feet less`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark(effects = listOf(SLOWED)), at = 0)
        val expected = (1..6).map { "$it/${it * 5}" }

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone hunter shark crawls through the water at double the cost`() {
        // Given
        val fight = aStripFight("W".repeat(10), aHunterShark(effects = listOf(conditioned(Condition.Prone))), at = 0)
        val expected = (1..4).map { "$it/${it * 10}" }

        // When
        val actual = fight.swimsOf(SHARK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half a stride halves what it can swim as well as walk`() {
        // Given
        val expected = Stride(15, 20)

        // When
        val actual = Stride(30, 40).half()

        // Then
        assertEquals(expected, actual)
    }
}
