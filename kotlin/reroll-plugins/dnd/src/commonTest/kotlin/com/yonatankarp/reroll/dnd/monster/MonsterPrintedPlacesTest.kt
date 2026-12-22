package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.action.Attack
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.feature.Pool
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stat block's actions keep their printed places whether the rules play them or leave them out: a Roar left out
// first, then a Claw (+4, 5 feet, 1d6 + 2 Slashing), and a Multiattack of three attacks.

private val CLAW = action("Claw", 4, 5, printed("1d6", 2, DamageType.Slashing))

private fun aBeastPrinting(vararg printed: Monster.Printed, text: String? = null) = Monster(
    12, 10, abilityScores(10, 14, 12, 3, 10, 5), 2, 3, printed.toList(), text,
    initiative = 2, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null,
    bonusTactics = emptySet(), creatureType = CreatureType.Beast,
)

private val ONE_BITE_AND_TWO_CLAWS = "Actions Multiattack. The beast makes one Bite attack and two Claw attacks. Claw. x"

class MonsterPrintedPlacesTest {
    @Test
    fun `a claw printed after a roar left out is known by its own place`() {
        // Given
        val expected = listOf(place(1))

        // When
        val actual = aBeastPrinting(Monster.Told("Roar", attackWithTheAction = false), CLAW).stats().actions.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the action at each place is the one printed there and none where it is left out or none is printed`() {
        // Given
        val expected = listOf(null, "Claw", null)

        // When
        val beast = aBeastPrinting(Monster.Told("Roar", attackWithTheAction = false), CLAW)
        val actual = (0..2).map { beast.action(it)?.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack's step naming an attack left out is the chosen claw again`() {
        // Given
        val expected = mapOf(place(1) to List(3) { place(1) })

        // When
        val beast = aBeastPrinting(Monster.Told("Bite", attackWithTheAction = true), CLAW, text = ONE_BITE_AND_TWO_CLAWS)
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack names no action left out that is no attack with the action alone`() {
        // Given
        val expected = mapOf(place(0) to listOf(place(0)))

        // When
        val bite = action("Bite", 4, 5, printed("1d6", 2, DamageType.Piercing))
        val beast = aBeastPrinting(bite, Monster.Told("Claw", attackWithTheAction = false), text = ONE_BITE_AND_TWO_CLAWS)
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an action left out is refused without a name`() {
        // Given
        val expected = "An action has a name"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Monster.Told("", attackWithTheAction = false) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack's step naming an attack left out is the chosen sting, not the claw printed first`() {
        // Given
        val sting = action("Sting", 4, 5, printed("1d6", 2, DamageType.Piercing))
        val expected = mapOf(place(0) to listOf(place(0)), place(2) to listOf(place(2), place(2)))

        // When
        val beast = aBeastPrinting(
            CLAW, Monster.Told("Bite", attackWithTheAction = true), sting,
            text = "Actions Multiattack. The beast makes one Bite attack and one Sting attack. Claw. x",
        )
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a multiattack's step naming an attack of limited use is no step, after an action left out`() {
        // Given
        val rock = Monster.Action(
            "Rock", Attack(5, listOf(printed("2d6", 3, DamageType.Bludgeoning)), Attack.Range(50, 25)),
            Monster.Action.Uses.Recharge(Pool.of("recharge:rock"), 6),
        )
        val expected = mapOf(place(1) to listOf(place(1)))

        // When
        val beast = aBeastPrinting(
            Monster.Told("Roar", attackWithTheAction = false), CLAW, rock,
            text = "Actions Multiattack. The beast makes one Claw attack and one Rock attack. Claw. x",
        )
        val actual = beast.stats().routines

        // Then
        assertEquals(expected, actual)
    }
}
