package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block of an odd 15 Hit Points is Bloodied at 7 or fewer, half of 15 being 7.5: a swarm made up with Bites for
// 1d4 Piercing, or 2d4 while it is not Bloodied.

private val A_SWARM_OF_FIFTEEN = Monster(
    10, 15, abilityScores(9, 11, 9, 2, 10, 3), 2, 1,
    listOf(
        Monster.Action(
            "Bites", action("Bites", 2, 5, printed("1d4", null, DamageType.Piercing)).attack,
            unbloodiedDamage = listOf(printed("2d4", null, DamageType.Piercing)),
        ),
    ),
    null,
    initiative = 0, speed = 30, damageResponse = DamageResponse.None, advantageDamage = null, bonusTactics = emptySet(),
    creatureType = CreatureType.Beast,
)

/** How many dice [this] stat block's first attack rolls at [hp] Hit Points. */
private fun Monster.diceAt(hp: Int): Int {
    val faces = listOf(1, 1, 1)
    val dice = ScriptedDice(faces)
    actionsAt(hp).first().attack.damage.forEach { it.amount.roll(stats(), dice, 1) }
    return faces.size - dice.left.size
}

class UnbloodiedActionsTest {
    @Test
    fun `at 8 of 15 hit points it is not bloodied and bites with two dice`() {
        // Given
        val expected = 2

        // When
        val actual = A_SWARM_OF_FIFTEEN.diceAt(8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at 7 of 15 hit points it is bloodied and bites with one die`() {
        // Given
        val expected = 1

        // When
        val actual = A_SWARM_OF_FIFTEEN.diceAt(7)

        // Then
        assertEquals(expected, actual)
    }
}
