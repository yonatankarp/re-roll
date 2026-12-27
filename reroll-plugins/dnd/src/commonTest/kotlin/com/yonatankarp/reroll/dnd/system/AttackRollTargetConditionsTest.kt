package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the target's conditions do to the attack roll: the fighter (longsword +5, shortbow +3) at a goblin warrior
// (Armor Class 15) on 5,4, from beside it on 5,5 unless the test moves the fighter. Advantage keeps the higher of two
// d20s, Disadvantage the lower.

private val PLAYER = ActorId.PLAYER

/** The fighter's attack with [action] from [from] at the goblin on 5,4 with [conditions] on it, on [faces]. */
private fun atTheGoblin(
    vararg conditions: Condition,
    from: Square = Square(5, 5),
    action: KnownAction.Id = LONGSWORD,
    faces: List<Int>,
): Attacked {
    val goblin = aGoblin(effects = conditions.map { given(it, by = GOBLIN) })
    return attacked(anArena(thePlayer(SRD_FIGHTER) to from, goblin to Square(5, 4)), PLAYER, action, GOBLIN, *faces.toIntArray())
}

class AttackRollTargetConditionsTest {
    @Test
    fun `a prone target beside the attacker is attacked with advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Prone, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone target 30 feet off is shot at with disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 3, 6, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = atTheGoblin(Condition.Prone, from = Square(5, 10), action = SHORTBOW, faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone target just 10 feet off is shot at with disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 3, 6, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = atTheGoblin(Condition.Prone, from = Square(5, 6), action = SHORTBOW, faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified, restrained, stunned or blinded target is attacked with advantage`() {
        // Given
        val table = listOf(Condition.Petrified, Condition.Restrained, Condition.Stunned, Condition.Blinded)
        val expected = table.map { Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15)) }

        // When
        val actual = table.map { atTheGoblin(it, faces = listOf(3, 15)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed target hit from beside it takes a critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_CRITICAL_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Paralyzed, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious target hit from beside it takes a critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_CRITICAL_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Unconscious, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed target shot from beside it takes a critical hit whatever the weapon`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_CRITICAL_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Paralyzed, action = SHORTBOW, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed target shot from 10 feet off takes a plain hit with advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Paralyzed, from = Square(5, 6), action = SHORTBOW, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unconscious target shot from 30 feet off takes a plain hit with advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Unconscious, from = Square(5, 10), action = SHORTBOW, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 misses a paralyzed target beside the attacker, and is no critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 1, 6, GOBLIN, 15, A_MISS, setAside = 1)), listOf(1, 1))

        // When
        val actual = atTheGoblin(Condition.Paralyzed, faces = listOf(1, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss on a paralyzed target beside the attacker is no critical hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 2)), listOf(3, 2))

        // When
        val actual = atTheGoblin(Condition.Paralyzed, faces = listOf(3, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned target hit from beside it takes only a plain hit`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = atTheGoblin(Condition.Stunned, faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `paralysis among other conditions still makes the hit critical`() {
        // Given: paralysis first of two, between two others, and unconsciousness last of two
        val table = listOf(
            listOf(Condition.Paralyzed, Condition.Poisoned),
            listOf(Condition.Poisoned, Condition.Paralyzed, Condition.Frightened),
            listOf(Condition.Poisoned, Condition.Unconscious),
        )
        val expected = table.map {
            Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_CRITICAL_HIT, setAside = 3)), listOf(3, 15))
        }

        // When
        val actual = table.map { atTheGoblin(*it.toTypedArray(), faces = listOf(3, 15)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible target is attacked with disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = atTheGoblin(Condition.Invisible, faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poisoned, frightened, grappled or incapacitated target gives no edge`() {
        // Given
        val table = listOf(Condition.Poisoned, Condition.Frightened, Condition.Grappled, Condition.Incapacitated)
        val expected = table.map { Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10)) }

        // When
        val actual = table.map { atTheGoblin(it, faces = listOf(10)) }

        // Then
        assertEquals(expected, actual)
    }
}
