package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.check.Dc
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block whose save action is left out, as one named for a spell is, keeps its Legendary Resistance and its
// Legendary Actions: a made-up wyrmling with a Rend, a Frost Breath that forces a save, three uses of Legendary
// Resistance a day, and a Legendary Action, Tail Swipe, that makes its Rend.

private val LEGENDARY_RESISTANCE = Monster.LegendaryResistance(3)

private val LEGENDARY_ACTIONS = Monster.Legendary(
    3, listOf(Monster.Legendary.Option.Attack("Tail Swipe", makes = 0, oncePerRound = false, moves = false)),
)

private val A_LEGENDARY_WYRMLING = Monster(
    15, 30, abilityScores(16, 12, 14, 6, 10, 8), 2, 1,
    listOf(
        action("Rend", 6, 5, printed("1d8", 3, DamageType.Slashing)),
        Monster.SaveAction("Frost Breath", 15, Monster.Save(Ability.Constitution, Dc.of(12), listOf(printed("3d6", null, DamageType.Cold)), halved = true)),
    ),
    null,
    initiative = 1,
    speed = 30,
    damageResponse = DamageResponse.None,
    advantageDamage = null,
    bonusTactics = emptySet(),
    creatureType = CreatureType.Dragon,
    legendaryResistance = LEGENDARY_RESISTANCE,
    legendary = LEGENDARY_ACTIONS,
)

class MonsterLeavingOutTest {
    @Test
    fun `a stat block with its save action left out keeps its legendary resistance and legendary actions`() {
        // Given: the Frost Breath, printed second
        val expected = LEGENDARY_RESISTANCE to LEGENDARY_ACTIONS

        // When
        val actual = A_LEGENDARY_WYRMLING.leavingOut(setOf(1)).let { it.legendaryResistance to it.legendary }

        // Then
        assertEquals(expected, actual)
    }
}
