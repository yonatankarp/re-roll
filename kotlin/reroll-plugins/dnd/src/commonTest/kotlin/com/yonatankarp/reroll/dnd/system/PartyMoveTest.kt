package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a companion moves: into reach of the attack worth clearly more than any it has from where it stands, at a foe it
// may attack, on the nearest square it can make it from this turn, or else a step toward that attack's foe; nowhere
// while a foe stands beside it. A ranged attack counts only from a square no foe stands beside, and nothing through a
// wall. The companion on 5,5 unless the test says otherwise.


/** A wall along row 5 from column 0 to column [to]. */
private fun aWallTo(to: Int) = groundWith(walls = squaresOfRow(5, 0, to))

/**
 * The companion with only a shortbow on 5,2, a goblin on 3 Hit Points behind a wall on row 5 (columns 0 to 9) on 5,8,
 * and another goblin on [second] with [effects] on it.
 */
private fun anArcherShutOut(second: Square, vararg effects: ActiveEffect) = theCompanionAmong(
    aCompanion(carrying = items("shortbow")),
    aGoblin(hp = 3) to Square(5, 8),
    aGoblin(GOBLIN_2, effects = effects.toList()) to second,
    at = Square(5, 2),
    playerAt = Square(25, 25),
    terrain = aWallTo(9),
)

class PartyMoveTest {
    @Test
    fun `the companion walks up to a goblin 35 feet off, to the first nearest square beside it`() {
        // Given
        val expected = squareAnswer(Square(4, 11))

        // When
        val actual = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 12)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion walks up to a goblin 35 feet off on the diagonal`() {
        // Given
        val expected = squareAnswer(Square(11, 11))

        // When
        val actual = theCompanionAmong(aCompanion(), aGoblin() to Square(12, 12)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion charmed by a goblin walks up to another goblin it may attack`() {
        // Given
        val charmed = aCompanion().copy(effects = listOf(given(Condition.Charmed, by = GOBLIN)))
        val expected = squareAnswer(Square(11, 11))

        // When
        val actual = theCompanionAmong(charmed, aGoblin() to Square(5, 12), aGoblin(GOBLIN_2) to Square(12, 12)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 50 feet off is too far to reach this turn, and the companion steps toward it`() {
        // Given
        val expected = squareAnswer(Square(1, 11))

        // When
        val actual = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 15)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion stays to shoot a goblin on 3 hit points that its savage shortbow likely finishes`() {
        // Given
        val expected = STAY_ANSWER

        // When
        val actual = threeGoblinsOff(hurt = 0, hurtHp = 3).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins 35 feet off the companion walks up to the hurt one when it is first`() {
        // Given
        val expected = squareAnswer(Square(0, 11))

        // When
        val actual = threeGoblinsOff(hurt = 0).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins 35 feet off the companion walks up to the hurt one when it is in the middle`() {
        // Given
        val expected = squareAnswer(Square(4, 11))

        // When
        val actual = threeGoblinsOff(hurt = 1).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of three goblins 35 feet off the companion walks up to the hurt one when it is last`() {
        // Given
        val expected = squareAnswer(Square(8, 11))

        // When
        val actual = threeGoblinsOff(hurt = 2).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside a goblin the companion stays, though another stands 35 feet off`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 12))
        val expected = STAY_ANSWER

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside a stunned goblin, worth more than any other, the companion stays`() {
        // Given
        val stunned = aGoblin(effects = listOf(given(Condition.Stunned, by = ActorId.PLAYER)))
        val fight = theCompanionAmong(aCompanion(), stunned to Square(5, 4), aGoblin(GOBLIN_2) to Square(5, 12))
        val expected = STAY_ANSWER

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having dashed, a companion whose shortbow reaches the goblin stays where it is`() {
        // Given
        val dashed = aCompanion(budget = ACTION_SPENT, effects = listOf(tookThe(Tactic.Dash, by = ALLY)))
        val fight = theCompanionAmong(dashed, aGoblin() to Square(5, 19)).havingMoved(30)
        val expected = STAY_ANSWER

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only a shortbow the companion shoots from where it stands`() {
        // Given
        val fight = theCompanionAmong(aCompanion(carrying = items("shortbow")), aGoblin() to Square(5, 12))
        val expected = swinging("shortbow", GOBLIN)

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only a shortbow the companion walks round a wall to a line on a goblin behind it`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = items("shortbow")),
            aGoblin() to Square(5, 8),
            at = Square(5, 2),
            playerAt = Square(25, 25),
            terrain = aWallTo(11),
        )
        val expected = squareAnswer(Square(11, 4))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer shut out shoots from the wall's end when the other goblin is stunned`() {
        // Given
        val expected = squareAnswer(Square(10, 5))

        // When
        val actual = anArcherShutOut(Square(11, 4), given(Condition.Stunned, by = ActorId.PLAYER)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer shut out keeps off the square beside the other goblin, awake`() {
        // Given
        val expected = squareAnswer(Square(9, 6))

        // When
        val actual = anArcherShutOut(Square(11, 4)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer shut out shoots from the wall's end when the other goblin stands farther off`() {
        // Given
        val expected = squareAnswer(Square(10, 5))

        // When
        val actual = anArcherShutOut(Square(12, 4)).partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside a goblin the companion stays and fights, though a hurt one stands 25 feet off`() {
        // Given
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 3) to Square(5, 10))
        val expected = STAY_ANSWER

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only a longsword, of three goblins 35 feet off the companion walks up to the hurt one in the middle`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = items("longsword")),
            *listOf(1, 5, 9).mapIndexed { place, x ->
                aGoblin(goblinNumbered(place), hp = if (place == 1) 3 else 10) to Square(x, 12)
            }.toTypedArray(),
        )
        val expected = squareAnswer(Square(4, 11))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `too far from a hurt goblin, the companion steps toward it rather than the nearer one`() {
        // Given
        val fight = theCompanionAmong(
            aCompanion(carrying = items("longsword")),
            aGoblin(hp = 3) to Square(15, 24),
            aGoblin(GOBLIN_2) to Square(15, 3),
            at = Square(15, 12),
            playerAt = Square(29, 29),
        )
        val expected = squareAnswer(Square(9, 18))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companion walks up to a goblin round the difficult squares before it, to the cheapest square beside it`() {
        // Given
        val ground = groundWith(difficult = setOf(Square(4, 10), Square(5, 10)))
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 11), terrain = ground)
        val expected = squareAnswer(Square(6, 10))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the square straight before the goblin difficult, the companion walks up to the first beside it`() {
        // Given
        val ground = groundWith(difficult = setOf(Square(5, 10)))
        val fight = theCompanionAmong(aCompanion(), aGoblin() to Square(5, 11), terrain = ground)
        val expected = squareAnswer(Square(4, 10))

        // When
        val actual = fight.partyMove()

        // Then
        assertEquals(expected, actual)
    }
}

/**
 * The companion with three goblins on row 12, on columns 1, 5 and 9, the one at [hurt] (0 to 2) on [hurtHp] Hit Points
 * (4 unless the test says otherwise).
 */
private fun threeGoblinsOff(hurt: Int, hurtHp: Int = 4) = theCompanionAmong(
    aCompanion(),
    *listOf(1, 5, 9).mapIndexed { place, x ->
        aGoblin(goblinNumbered(place), hp = if (place == hurt) hurtHp else 10) to Square(x, 12)
    }.toTypedArray(),
)
