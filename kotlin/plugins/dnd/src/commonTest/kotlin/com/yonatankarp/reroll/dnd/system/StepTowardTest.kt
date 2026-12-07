package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a monster that chose to move steps to: within its farthest attack's reach of the nearest foe, by the shortest
// walk round the walls; of the squares that get it as close, the one off difficult terrain, then the nearest, in the
// order the squares are found, and for one that fights from range the one with the most cover from its foes. Nowhere
// when no square gets it closer.

private val A = ActorId("a")
private val B = ActorId("b")

/** The goblin whose scimitar reaches 10 feet on [pike], the fighter on [fighter], on [ground]. */
private fun aPikeGoblinGoingFor(fighter: Square, pike: Square = Square(5, 0), ground: Terrain = groundWith()) =
    anArena(aPikeGoblin() to pike, thePlayer(SRD_FIGHTER) to fighter, terrain = ground)

/** The fighter boxed in on 5, 8 by walls, a gap above it, with the archer goblin on 5, 2. */
private val AROUND_THE_FIGHTER = squaresOfRow(5, 1, 9) +
    setOf(Square(4, 6), Square(6, 6), Square(4, 7), Square(6, 7), Square(4, 8), Square(6, 8)) + squaresOfRow(9, 4, 6)

class StepTowardTest {
    @Test
    fun `the goblin steps its whole speed toward the fighter, to the first square found as near`() {
        // Given
        val expected = squareAnswer(Square(0, 6))

        // When
        val actual = aPikeGoblinGoingFor(Square(5, 12)).policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of squares as near the goblin keeps off difficult terrain`() {
        // Given
        val fight = aPikeGoblinGoingFor(Square(5, 12), ground = groundWith(difficult = setOf(Square(0, 6))))
        val expected = squareAnswer(Square(1, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin passes over two squares of difficult terrain for the third`() {
        // Given
        val fight = aPikeGoblinGoingFor(Square(5, 12), ground = groundWith(difficult = setOf(Square(0, 6), Square(1, 6))))
        val expected = squareAnswer(Square(2, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin near the fighter stops at the cheapest square in reach`() {
        // Given
        val expected = squareAnswer(Square(3, 2))

        // When
        val actual = aPikeGoblinGoingFor(Square(5, 4)).policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin steps diagonally toward a fighter off to the side`() {
        // Given
        val expected = squareAnswer(Square(6, 1))

        // When
        val actual = aPikeGoblinGoingFor(Square(9, 4), pike = Square(0, 0)).policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin walks round the end of a wall between it and the fighter`() {
        // Given
        val fight = aPikeGoblinGoingFor(Square(5, 8), pike = Square(5, 2), ground = groundWith(walls = squaresOfRow(5, 2, 8)))
        val expected = squareAnswer(Square(3, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin steps toward the nearer foe, last in the order`() {
        // Given
        val fight = anArena(
            aPikeGoblin() to Square(5, 0),
            anAlly(A) to Square(5, 14),
            thePlayer(SRD_FIGHTER) to Square(5, 8),
        )
        val expected = squareAnswer(Square(3, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that dashed walks on toward the fighter`() {
        // Given
        val dashed = aPikeGoblin().copy(budget = ACTION_SPENT, effects = listOf(tookThe(Tactic.Dash, GOBLIN)))
        val fight = anArena(dashed to Square(5, 0), thePlayer(SRD_FIGHTER) to Square(5, 25)).havingMoved(30)
        val expected = squareAnswer(Square(0, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer with no square nearer a line to the boxed-in fighter stays`() {
        // Given
        val fight = anArena(
            anArcherGoblin() to Square(5, 2),
            thePlayer(SRD_FIGHTER) to Square(5, 8),
            terrain = groundWith(walls = AROUND_THE_FIGHTER),
        )
        val expected = STAY_ANSWER

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer boxed off by two walls walks round them to a line to the fighter`() {
        // Given
        val walls = squaresOfRow(4, 2, 8) + squaresOfRow(9, 2, 8)
        val fight = anArena(
            anArcherGoblin() to Square(5, 2),
            thePlayer(SRD_FIGHTER) to Square(5, 12),
            terrain = groundWith(walls = walls, half = setOf(Square(4, 7))),
        )
        val expected = squareAnswer(Square(11, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer with the fighter out of range steps to the first square found as near`() {
        // Given
        val fight = anArena(anArcherGoblin() to Square(0, 5), thePlayer(SRD_FIGHTER) to Square(29, 5))
        val expected = squareAnswer(Square(6, 0))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer with the fighter out of range takes the square as near with cover from it`() {
        // Given
        val fight = anArena(
            anArcherGoblin() to Square(0, 5),
            thePlayer(SRD_FIGHTER) to Square(29, 5),
            terrain = groundWith(half = setOf(Square(7, 7))),
        )
        val expected = squareAnswer(Square(6, 7))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrower between two foes takes no cover from the square it leaves`() {
        // Given
        val fight = anArena(
            aGoblin(statBlock = testMonster("thrower")) to Square(10, 10),
            thePlayer(SRD_FIGHTER) to Square(10, 20),
            anAlly(A) to Square(10, 0),
        )
        val expected = squareAnswer(Square(6, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrower counts the whole walk from a square in reach behind total cover, and steps where it has a line`() {
        // Given
        val fight = anArena(
            aGoblin(statBlock = testMonster("thrower")) to Square(10, 2),
            thePlayer(SRD_FIGHTER) to Square(5, 11),
            terrain = groundWith(
                walls = squaresOfRow(9, 2, 8) + squaresOfRow(10, 9, 15),
                difficult = setOf(Square(6, 13)),
                half = setOf(Square(9, 6), Square(13, 5)),
                threeQuarters = setOf(Square(1, 3)),
            ),
        )
        val expected = squareAnswer(Square(6, 4))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin crosses a row of difficult terrain to stop off it`() {
        // Given
        val fight = aPikeGoblinGoingFor(Square(5, 4), ground = groundWith(difficult = squaresOfRow(2, 0, 10)))
        val expected = squareAnswer(Square(3, 3))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with a glaive stops as far off as its glaive reaches`() {
        // Given
        val fight = anArena(aGlaiveGoblin() to Square(5, 0), thePlayer(SRD_FIGHTER) to Square(5, 4))
        val expected = squareAnswer(Square(3, 2))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin steps toward the nearest of three foes, first in the order`() {
        // Given
        val fight = anArena(
            aPikeGoblin() to Square(5, 0),
            thePlayer(SRD_FIGHTER) to Square(5, 8),
            anAlly(A) to Square(9, 14),
            anAlly(B) to Square(1, 20),
        )
        val expected = squareAnswer(Square(3, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin steps toward the nearest of three foes, in the middle of the order`() {
        // Given
        val fight = anArena(
            aPikeGoblin() to Square(5, 0),
            anAlly(A) to Square(9, 14),
            thePlayer(SRD_FIGHTER) to Square(5, 8),
            anAlly(B) to Square(1, 20),
        )
        val expected = squareAnswer(Square(3, 6))

        // When
        val actual = fight.policyMove()

        // Then
        assertEquals(expected, actual)
    }
}
