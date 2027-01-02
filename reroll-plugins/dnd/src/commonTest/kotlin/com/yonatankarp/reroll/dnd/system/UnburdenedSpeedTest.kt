package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import kotlin.test.Test
import kotlin.test.assertEquals

// Speed a feature adds out of some armour, to a human's 30 feet: a barbarian's Fast Movement adds 10 out of Heavy armour,
// and a monk's Unarmored Movement adds its class table's feet, 10 at level 2 and 15 at level 6, out of any armour and a
// Shield. The barbarian, of 17 Strength, is strong enough for chain mail, which takes nothing off.

private val FAST_MOVEMENT = Feature(
    featureId("fast-movement"), "Fast Movement",
    listOf(Passive.UnburdenedSpeed(Formula(10, emptyList(), null), Passive.UnburdenedSpeed.LostIn.HeavyArmour)), null, emptyList(),
)

private val FEET_A_MONK_ADDS = ScalingKey.of("unarmoredMovement")

private val UNARMORED_MOVEMENT = Feature(
    featureId("unarmored-movement"), "Unarmored Movement",
    listOf(
        Passive.UnburdenedSpeed(
            Formula(0, listOf(Formula.Term.Scaling(FEET_A_MONK_ADDS)), null), Passive.UnburdenedSpeed.LostIn.ArmourOrShield,
        ),
    ),
    null, emptyList(),
)

private val A_FAST_BARBARIAN = buildOf(
    abilityScores(17, 13, 15, 10, 10, 10),
    levels = levels(characterClass("srd52:class/barbarian", grants = mapOf(Level.of(5) to listOf(FAST_MOVEMENT))), 5),
).built()

private val UNARMORED_MONK = characterClass(
    "srd52:class/monk",
    grants = mapOf(Level.of(2) to listOf(UNARMORED_MOVEMENT)),
    scaling = (2..5).associate { Level.of(it) to mapOf(FEET_A_MONK_ADDS to 10) } + (Level.of(6) to mapOf(FEET_A_MONK_ADDS to 15)),
)

/** The player as [build], with only [gear] at hand and [exhaustion] levels of Exhaustion. */
private fun wearing(build: CharacterBuild, vararg gear: String, exhaustion: Int = 0): Actor =
    thePlayer(SRD_FIGHTER).copy(
        build = build, inventory = Actor.Inventory(items(*gear), emptyList()), exhaustion = Actor.Exhaustion.of(exhaustion),
    )

private fun aMonkOfLevel(level: Int) = buildOf(levels = levels(UNARMORED_MONK, level)).built()

class UnburdenedSpeedTest {
    @Test
    fun `a barbarian with fast movement walks 40 feet in medium armour behind a shield`() {
        // Given
        val barbarian = wearing(A_FAST_BARBARIAN, "scale-mail", "shield")
        val expected = 40

        // When
        val actual = barbarian.walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barbarian with fast movement walks a human's 30 feet in heavy armour`() {
        // Given
        val barbarian = wearing(A_FAST_BARBARIAN, "chain-mail")
        val expected = 30

        // When
        val actual = barbarian.walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk out of armour walks as much faster as its level's table says`() {
        // Given
        val expected = listOf(30, 40, 40, 45)

        // When
        val actual = listOf(1, 2, 5, 6).map { wearing(aMonkOfLevel(it)).walkingSpeed(PARTY_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk in any armour walks a human's 30 feet`() {
        // Given
        val expected = 30

        // When
        val actual = wearing(aMonkOfLevel(2), "scale-mail").walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk behind a shield walks a human's 30 feet`() {
        // Given
        val expected = 30

        // When
        val actual = wearing(aMonkOfLevel(2), "shield").walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monk with a weapon that is no monk weapon keeps its faster walk`() {
        // Given
        val expected = 40

        // When
        val actual = wearing(aMonkOfLevel(2), "longsword").walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `exhaustion takes its feet off the faster walk`() {
        // Given: two levels take 10 feet
        val expected = 30

        // When
        val actual = wearing(aMonkOfLevel(2), exhaustion = 2).walkingSpeed(PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
