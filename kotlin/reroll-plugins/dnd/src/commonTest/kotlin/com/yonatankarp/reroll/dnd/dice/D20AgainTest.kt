package com.yonatankarp.reroll.dnd.dice

import kotlin.test.Test
import kotlin.test.assertEquals

// A d20 roll with Advantage or Disadvantage rolled again rerolls one die only, the lower, beside the higher one kept.
// Over every pair of d20s and every fresh face, that is never better than the better of the two one-die rerolls the
// rules allow, nor worse, and it rolls exactly one d20.

private val FACES = 1..20

private fun counted(edge: Edge, first: Int, second: Int): Int = if (edge == Edge.Advantage) maxOf(first, second) else minOf(first, second)

/** Each pair (lower, higher) and fresh face where rolling again under [edge] differs from the best one-die reroll, or rolls other than one die. */
private fun offFromOneDie(edge: Edge): List<Triple<Int, Int, Int>> = FACES.flatMap { lower ->
    (lower..20).flatMap { higher ->
        FACES.mapNotNull { fresh ->
            val dice = ScriptedDice(listOf(fresh, 1))
            val again = dice.d20Again(edge, face(higher)).counts.value
            val bestOneDie = maxOf(counted(edge, fresh, higher), counted(edge, fresh, lower))
            Triple(lower, higher, fresh).takeIf { again != bestOneDie || dice.left != listOf(1) }
        }
    }
}

class D20AgainTest {
    @Test
    fun `with advantage rolling again is the best one-die reroll, never better`() {
        // Given
        val expected = emptyList<Triple<Int, Int, Int>>()

        // When
        val actual = offFromOneDie(Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage rolling again is the best one-die reroll, never better`() {
        // Given
        val expected = emptyList<Triple<Int, Int, Int>>()

        // When
        val actual = offFromOneDie(Edge.Disadvantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a roll with an edge sets aside the die that does not count, and a roll of one die sets none aside`() {
        // Given
        val expected = listOf(D20Rolled(face(16), face(3)), D20Rolled(face(3), face(16)), D20Rolled(face(3), null))

        // When
        val actual = listOf(Edge.Advantage, Edge.Disadvantage, Edge.None).map { ScriptedDice(listOf(3, 16)).d20Rolled(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rolled again with no edge, a kept die does not count`() {
        // Given
        val expected = D20Rolled(face(5), null)

        // When
        val actual = ScriptedDice(listOf(5)).d20Again(Edge.None, face(18))

        // Then
        assertEquals(expected, actual)
    }
}
