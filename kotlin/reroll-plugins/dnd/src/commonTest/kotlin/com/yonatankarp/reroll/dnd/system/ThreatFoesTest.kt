package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom a creature's threat is weighed against: its first six foes still standing in the Initiative order, its damage
// spread evenly over them. The fighter (longsword +5, 1d8+3) on 5,5 and goblin warriors (Armor Class 15) far off on
// row 15, a restrained one easier to hit.

private val PLAYER = ActorId.PLAYER
private val SEVENTH = ActorId("goblin-7")

/** A goblin warrior restrained, so likely to be hit with advantage. */
private fun restrained(id: ActorId): Actor = aGoblin(id, effects = listOf(given(Condition.Restrained, by = PLAYER)))

/** Goblin warriors `goblin-<n>` for each n of [numbers], each on column n of row 15. */
private fun goblins(numbers: IntRange): Array<Pair<Actor, Square>> =
    numbers.map { aGoblin(ActorId("goblin-$it")) to Square(it, 15) }.toTypedArray()

class ThreatFoesTest {
    @Test
    fun `of two goblins, one prone, the fighter's threat is the mean of the two`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), aGoblin(GOBLIN_2, effects = listOf(given(Condition.Prone, by = PLAYER))) to Square(6, 15))
        val expected = 5.305781250000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin first of seven counts`() {
        // Given
        val fight = theFighterFacing(restrained(SEVENTH) to Square(7, 15), *goblins(1..6))
        val expected = 4.656093750000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin sixth of seven counts`() {
        // Given
        val fight = theFighterFacing(*goblins(1..5), restrained(SEVENTH) to Square(7, 15), *goblins(6..6))
        val expected = 4.656093750000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a restrained goblin seventh of seven is past the six weighed`() {
        // Given
        val fight = theFighterFacing(*goblins(1..6), restrained(SEVENTH) to Square(7, 15))
        val expected = 4.331250000000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down is no foe to weigh`() {
        // Given
        val fight = theFighterFacing(aGoblin(hp = 0) to Square(5, 15), restrained(GOBLIN_2) to Square(6, 15))
        val expected = 6.280312500000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no foe standing the fighter threatens nothing`() {
        // Given
        val fight = theFighterFacing(aGoblin(hp = 0) to Square(5, 15))
        val expected = 0.0

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin archer beside a downed ally of the fighter shoots only the fighter, with neither edge`() {
        // Given
        val fight = theFighterFacing(anArcherGoblin() to Square(5, 15), anAlly(hp = 0) to Square(5, 14))
        val expected = 1.7325000000000002

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
