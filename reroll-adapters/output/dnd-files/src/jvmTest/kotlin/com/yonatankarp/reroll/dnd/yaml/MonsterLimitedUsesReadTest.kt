package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's action of limited use: one whose cost spends a use of a pool besides the action, recharging on its
// `recharge` number or used its `perDay` times, once where it prints neither. Its recharge and uses are read on an
// action left out for another reason too, and its cost is not told.

private const val A_BITE_ATTACK =
    "{ kind: attack, attack: { type: weapon, flatBonus: 4 }, damage: [{ amount: { dice: 1d4 }, type: piercing }] }"

/** A Bite whose cost spends a use of `day:bite` besides the action, resolved by [resolution], with [keys] beside its name. */
private fun aBiteSpendingAUse(keys: String, resolution: String = A_BITE_ATTACK) =
    "{ name: Bite, $keys activation: { cost: [action, { resource: 'day:bite' }], " +
        "targeting: { creatures: 1, range: 5, side: enemy }, resolution: $resolution } }"

private val BITES = Pool.of("day:bite")

class MonsterLimitedUsesReadTest {
    @Test
    fun `an attack that recharges is read with its recharge number and tells nothing`() {
        // Given
        val expected = listOf<Monster.Action.Uses?>(Monster.Action.Uses.Recharge(BITES, 5)) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aBiteSpendingAUse("recharge: 5,")}]")
        val actual = read.monster.actions.map { it.uses } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack used so many times a day is read with its uses`() {
        // Given
        val expected = listOf<Monster.Action.Uses?>(Monster.Action.Uses.PerDay(BITES, 3)) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aBiteSpendingAUse("perDay: 3,")}]")
        val actual = read.monster.actions.map { it.uses } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack spending a use that prints neither a recharge nor uses a day is used once`() {
        // Given
        val expected = listOf<Monster.Action.Uses?>(Monster.Action.Uses.PerDay(BITES, 1)) to emptyList<NotPlayedYet>()

        // When
        val read = aMonsterWith("actions: [${aBiteSpendingAUse("")}]")
        val actual = read.monster.actions.map { it.uses } to read.notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack printing both a recharge and uses a day is told by its uses and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.perDay", "perDay"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${aBiteSpendingAUse("recharge: 5, perDay: 2,")}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack used so many times a day with no pool to count them in is told and left out`() {
        // Given
        val expected = listOf(NotPlayedYet("actions.0.perDay", "perDay"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [{ name: Claw, perDay: 2, activation: ${clawResolvedBy(A_BITE_ATTACK)} }]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save action of limited use that does nothing is told by its damage alone`() {
        // Given
        val roar = "{ kind: save, ability: wis, dc: { base: 12 }, onFail: [] }"
        val expected = listOf(NotPlayedYet("actions.0.activation.resolution.damage", "damage"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${aBiteSpendingAUse("recharge: 5,", roar)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an attack spending uses of two pools is told by its cost and left out`() {
        // Given
        val twoPools = "{ cost: [action, { resource: 'day:bite' }, { resource: 'day:jaws' }], " +
            "targeting: { creatures: 1, range: 5, side: enemy }, resolution: $A_BITE_ATTACK }"
        val expected = listOf(NotPlayedYet("actions.0.activation.cost", "cost"), NotPlayedYet("", "monster"))

        // When
        val actual = aMonsterWith("actions: [${anAttack("Bite", twoPools)}]").notPlayed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a recharge on a 7 is refused`() {
        // Given
        val expected = listOf("0.actions.0.recharge: must be at most 6")

        // When
        val actual = toldOfAMonsterWith("actions: [${aBiteSpendingAUse("recharge: 7,")}]")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a recharge on a 1 is refused`() {
        // Given
        val expected = listOf("0.actions.0.recharge: must be at least 2")

        // When
        val actual = toldOfAMonsterWith("actions: [${aBiteSpendingAUse("recharge: 1,")}]")

        // Then
        assertEquals(expected, actual)
    }
}
