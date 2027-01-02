package com.yonatankarp.reroll.dnd.monster

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.creature.type.CreatureType
import com.yonatankarp.reroll.dnd.damage.DamageResponse
import com.yonatankarp.reroll.dnd.damage.DamageType
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block whose save action is left out, as one named for a spell is, keeps every trait it prints beside its
// actions: a made-up wyrmling with a Rend, a Frost Breath that forces a save, three uses of Legendary Resistance a day,
// a Legendary Action, Tail Swipe, that makes its Rend, water breathing, a 10-minute held breath, a weakness to water,
// Magic Resistance, a challenge rating of 9, Pack Tactics, Undead Fortitude and Regeneration of 10.

private val LEGENDARY_RESISTANCE = Monster.LegendaryResistance(3)

private val LEGENDARY_ACTIONS = Monster.Legendary(
    3, listOf(Monster.Legendary.Option.Makes("Tail Swipe", makes = 0, oncePerRound = false, moves = false)),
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
    breathesWater = true,
    holdBreath = 10,
    waterSusceptible = true,
    magicResistance = true,
    challenge = Challenge(9.0),
    packTactics = true,
    undeadFortitude = true,
    regeneration = Monster.Regeneration(10, emptySet()),
)

// The wyrmling's Legendary Actions with a Frost Jolt, making its Frost Breath, after or in place of its Tail Swipe.
private fun withAFrostJolt(swipes: Boolean) = Monster(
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
    legendary = Monster.Legendary(3, listOfNotNull(LEGENDARY_ACTIONS.options.single().takeIf { swipes }, FROST_JOLT)),
)

private val FROST_JOLT = Monster.Legendary.Option.Makes("Frost Jolt", makes = 1, oncePerRound = true, moves = false)

class MonsterLeavingOutTest {
    @Test
    fun `a legendary option making the save action left out is told with it, the others kept`() {
        // Given
        val expected = LEGENDARY_ACTIONS.options + Monster.Legendary.Option.Told

        // When
        val actual = withAFrostJolt(swipes = true).leavingOut(setOf(1)).legendary?.options

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block whose only legendary option makes the save action left out has no legendary actions`() {
        // Given
        val expected: Monster.Legendary? = null

        // When
        val actual = withAFrostJolt(swipes = false).leavingOut(setOf(1)).legendary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with its save action left out keeps its legendary resistance and legendary actions`() {
        // Given: the Frost Breath, printed second
        val expected = LEGENDARY_RESISTANCE to LEGENDARY_ACTIONS

        // When
        val actual = A_LEGENDARY_WYRMLING.leavingOut(setOf(1)).let { it.legendaryResistance to it.legendary }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with its save action left out keeps its water traits, magic resistance, challenge, pack tactics, undead fortitude and regeneration`() {
        // Given: the Frost Breath, printed second
        val expected = listOf(true, 10, true, true, Challenge(9.0), true, true, Monster.Regeneration(10, emptySet()))

        // When
        val actual = A_LEGENDARY_WYRMLING.leavingOut(setOf(1)).let {
            listOf(it.breathesWater, it.holdBreath, it.waterSusceptible, it.magicResistance, it.challenge, it.packTactics, it.undeadFortitude, it.regeneration)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stat block with its save action left out is not played whole`() {
        // Given: the Frost Breath, printed second
        val expected = false

        // When
        val actual = A_LEGENDARY_WYRMLING.leavingOut(setOf(1)).wholly

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `legendary actions with an option left out keep their higher count in the lair`() {
        // Given: three uses, four in its lair, the Frost Jolt making the Frost Breath left out
        val legendary = Monster.Legendary(3, LEGENDARY_ACTIONS.options + FROST_JOLT, usesInLair = 4)

        // When
        val actual = legendary.leavingOut(setOf(1))?.usesInLair

        // Then
        assertEquals(4, actual)
    }
}
