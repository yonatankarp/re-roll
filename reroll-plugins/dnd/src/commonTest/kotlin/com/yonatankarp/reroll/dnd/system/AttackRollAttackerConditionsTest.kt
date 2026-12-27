package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the attacker's own conditions do to its attack roll, and how Advantage and Disadvantage cancel: the fighter
// (longsword +5) on 5,5 at a goblin warrior (Armor Class 15) beside it on 5,4.

private val PLAYER = ActorId.PLAYER

/** The fighter with [effects] on it, at the goblin beside it with [goblinsEffects] on that, on [faces]. */
private fun theFighterWith(
    vararg effects: ActiveEffect,
    goblinsEffects: List<ActiveEffect> = emptyList(),
    faces: List<Int>,
): Attacked {
    val fight = anArena(
        thePlayer(SRD_FIGHTER, effects = effects.toList()) to Square(5, 5),
        aGoblin(effects = goblinsEffects) to Square(5, 4),
    )
    return attacked(fight, PLAYER, LONGSWORD, GOBLIN, *faces.toIntArray())
}

class AttackRollAttackerConditionsTest {
    @Test
    fun `a poisoned, prone, restrained or blinded attacker has disadvantage`() {
        // Given
        val table = listOf(Condition.Poisoned, Condition.Prone, Condition.Restrained, Condition.Blinded)
        val expected = table.map { Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3)) }

        // When
        val actual = table.map { theFighterWith(given(it, by = PLAYER), faces = listOf(15, 3)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible attacker has advantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 3)), listOf(3, 15))

        // When
        val actual = theFighterWith(given(Condition.Invisible, by = PLAYER), faces = listOf(3, 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned, charmed or deafened attacker has no edge`() {
        // Given
        val table = listOf(Condition.Stunned, Condition.Charmed, Condition.Deafened)
        val expected = table.map { Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10)) }

        // When
        val actual = table.map { theFighterWith(given(it, by = GOBLIN), faces = listOf(10)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker grappled by its target has no edge`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = theFighterWith(given(Condition.Grappled, by = GOBLIN), faces = listOf(10))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker grappled by another creature has disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = theFighterWith(given(Condition.Grappled, by = GOBLIN_2), faces = listOf(15, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker grappled by two others has disadvantage`() {
        // Given
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 3, 8, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 3))

        // When
        val actual = theFighterWith(
            given(Condition.Grappled, by = GOBLIN_2), given(Condition.Grappled, by = GOBLIN_3), faces = listOf(15, 3),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attacker grappled by its target among others has no edge, wherever its target's hold comes`() {
        // Given: the target's hold first, between the others', and last
        val table = listOf(
            listOf(GOBLIN, GOBLIN_2, GOBLIN_3),
            listOf(GOBLIN_2, GOBLIN, GOBLIN_3),
            listOf(GOBLIN_2, GOBLIN_3, GOBLIN),
        )
        val expected = table.map { Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10)) }

        // When
        val actual = table.map { holders ->
            theFighterWith(*holders.map { given(Condition.Grappled, by = it) }.toTypedArray(), faces = listOf(10))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage and disadvantage cancel to one d20`() {
        // Given: a poisoned fighter at a prone goblin beside it
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = theFighterWith(
            given(Condition.Poisoned, by = PLAYER),
            goblinsEffects = listOf(given(Condition.Prone, by = GOBLIN)),
            faces = listOf(10),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one advantage cancels three disadvantages`() {
        // Given: a poisoned, restrained and frightened fighter at a stunned goblin
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = theFighterWith(
            given(Condition.Poisoned, by = PLAYER),
            given(Condition.Restrained, by = PLAYER),
            given(Condition.Frightened, by = GOBLIN),
            goblinsEffects = listOf(given(Condition.Stunned, by = GOBLIN)),
            faces = listOf(10),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one disadvantage cancels three advantages, so one d20 is rolled`() {
        // Given: an invisible, poisoned fighter at a stunned and prone goblin
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_HIT)), listOf(10))

        // When
        val actual = theFighterWith(
            given(Condition.Invisible, by = PLAYER),
            given(Condition.Poisoned, by = PLAYER),
            goblinsEffects = listOf(given(Condition.Stunned, by = GOBLIN), given(Condition.Prone, by = GOBLIN)),
            faces = listOf(10),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a paralyzed target beside is hit critically even when the edges cancel`() {
        // Given: an invisible, poisoned fighter at a stunned, paralyzed and prone goblin
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 10, 15, GOBLIN, 15, A_CRITICAL_HIT)), listOf(10))

        // When
        val actual = theFighterWith(
            given(Condition.Invisible, by = PLAYER),
            given(Condition.Poisoned, by = PLAYER),
            goblinsEffects = listOf(
                given(Condition.Stunned, by = GOBLIN),
                given(Condition.Paralyzed, by = GOBLIN),
                given(Condition.Prone, by = GOBLIN),
            ),
            faces = listOf(10),
        )

        // Then
        assertEquals(expected, actual)
    }
}
