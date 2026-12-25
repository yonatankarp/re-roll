package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A ranged attack has Disadvantage with a foe standing beside the attacker, and past its normal range. The fighter's
// shortbow (+3, 80 feet, out to 320 with Disadvantage) from 5,10 at a goblin warrior (Armor Class 15) on 5,4, 30 feet
// off, unless the test places them otherwise.

private val PLAYER = ActorId.PLAYER

/** The fighter on 5,10 shooting the goblin on 5,4, with [others] where given, their turns after the goblin's. */
private fun theFighterShooting(vararg others: Pair<Actor, Square>, faces: List<Int>) = attacked(
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4), *others),
    PLAYER, SHORTBOW, GOBLIN, *faces.toIntArray(),
)

private val A_PLAIN_MISS = Attacked(listOf(reported(PLAYER, SHORTBOW, 10, 13, GOBLIN, 15, A_MISS)), listOf(10))

private val A_HAMPERED_MISS = Attacked(listOf(reported(PLAYER, SHORTBOW, 3, 6, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

class AttackRollRangeTest {
    @Test
    fun `a shot with no foe beside the archer has no edge`() {
        // Given
        val expected = A_PLAIN_MISS

        // When
        val actual = theFighterShooting(faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shot with a goblin beside the archer has disadvantage`() {
        // Given
        val expected = A_HAMPERED_MISS

        // When
        val actual = theFighterShooting(aGoblin(GOBLIN_2) to Square(6, 11), faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the archer hampers it wherever it comes in the order`() {
        // Given: the goblin beside first in the order, between two far off, and last of three
        val table = listOf(
            anArena(aGoblin(GOBLIN_2) to Square(6, 11), thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4)),
            anArena(
                aGoblin(GOBLIN_3) to Square(20, 20), thePlayer(SRD_FIGHTER) to Square(5, 10),
                aGoblin(GOBLIN_2) to Square(6, 9), aGoblin() to Square(5, 4),
            ),
            anArena(
                thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4), aGoblin(GOBLIN_3) to Square(20, 20),
                aGoblin(GOBLIN_2) to Square(4, 9),
            ),
        )
        val expected = table.map { A_HAMPERED_MISS }

        // When
        val actual = table.map { attacked(it, PLAYER, SHORTBOW, GOBLIN, 15, 3) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet from the archer does not hamper it`() {
        // Given
        val expected = A_PLAIN_MISS

        // When
        val actual = theFighterShooting(aGoblin(GOBLIN_2) to Square(7, 10), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned goblin beside the archer does not hamper it`() {
        // Given
        val stunned = aGoblin(GOBLIN_2, effects = listOf(given(Condition.Stunned, by = GOBLIN_2)))
        val expected = A_PLAIN_MISS

        // When
        val actual = theFighterShooting(stunned to Square(6, 11), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points beside the archer does not hamper it`() {
        // Given
        val expected = A_PLAIN_MISS

        // When
        val actual = theFighterShooting(aGoblin(GOBLIN_2, hp = 0) to Square(6, 11), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin beside the archer still hampers it`() {
        // Given
        val prone = aGoblin(GOBLIN_2, effects = listOf(given(Condition.Prone, by = GOBLIN_2)))
        val expected = A_HAMPERED_MISS

        // When
        val actual = theFighterShooting(prone to Square(6, 11), faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally beside the archer does not hamper it`() {
        // Given
        val expected = A_PLAIN_MISS

        // When
        val actual = theFighterShooting(anAlly() to Square(6, 11), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the archer but not in the initiative order does not hamper it`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 4))
            .withOutsider(aGoblin(GOBLIN_2), Square(6, 11))
        val expected = A_PLAIN_MISS

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `shooting the goblin beside the archer has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin() to Square(5, 9))
        val expected = A_HAMPERED_MISS

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's shortbow at the fighter beside it has disadvantage`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Attacked(listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 3, 7, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin shooting the fighter is hampered by the fighter's ally beside it`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 10), anAlly() to Square(6, 5),
        )
        val expected = Attacked(listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 3, 7, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin beside a goblin archer does not hamper it`() {
        // Given
        val fight = anArena(
            aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin(GOBLIN_2, hp = 0) to Square(6, 4),
        )
        val expected = Attacked(listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block's shortbow has no long range, so 80 feet off it has no edge`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 20))
        val expected = Attacked(listOf(reported(GOBLIN, GOBLIN_SHORTBOW, 15, 19, PLAYER, 19, A_HIT)), listOf(15))

        // When
        val actual = attacked(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack at a goblin beside the caster has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, CAST_FIRE_BOLT, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = attacked(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown at a goblin beside the thrower has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(lightAttack(PLAYER, THROWN_DAGGER), reported(PLAYER, THROWN_DAGGER, 3, 7, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = attacked(fight, PLAYER, THROWN_DAGGER, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the party hasn't seen beside the archer in the dark still hampers it, the roll taking two d20s`() {
        // Given
        val fight = aGoblinInTheDarkBesideTheFighter()
        val expected = listOf(15, 3)

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN_2, 15, 3).rolls

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shot at the shortbow's normal range of 80 feet has no edge`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 20), aGoblin() to Square(5, 4))
        val expected = A_PLAIN_MISS

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a shot 85 feet off, past the normal range, has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 21), aGoblin() to Square(5, 4))
        val expected = A_HAMPERED_MISS

        // When
        val actual = attacked(fight, PLAYER, SHORTBOW, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown 25 feet, past its normal range of 20, has disadvantage`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 9), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(lightAttack(PLAYER, THROWN_DAGGER), reported(PLAYER, THROWN_DAGGER, 3, 7, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = attacked(fight, PLAYER, THROWN_DAGGER, GOBLIN, 15, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack 120 feet off has no long range to hamper it`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 28), aGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, CAST_FIRE_BOLT, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = attacked(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 10)

        // Then
        assertEquals(expected, actual)
    }
}
