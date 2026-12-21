package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.SECOND_WIND
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.ScalingKey
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// What a class's levels grant a build: features, in the order first granted, and the scaling numbers of its table.

private val SECOND_WIND_USES = ScalingKey.of("secondWind")

private val ACTION_SURGE_USES = ScalingKey.of("actionSurge")

/** A class made up for a test, granting Second Wind at its first level and giving secondWind 9 there. */
private val A_WINDY_CLASS = characterClass(
    "test:class/windy",
    grants = mapOf(Level.of(1) to listOf(SECOND_WIND)),
    scaling = mapOf(Level.of(1) to mapOf(SECOND_WIND_USES to 9)),
)

private fun CharacterBuild.featureIds() = features.map { it.id }

class CharacterBuildGrantsTest {
    @Test
    fun `features come as granted, the species and background first, then level by level its class's grants before its feats`() {
        // Given
        val expected = listOf(
            "human-traits", "savage-attacker", "second-wind", "defense", "alert", "action-surge", "tactical-mind",
        ).map(::featureId)

        // When
        val actual = fighterPregen(2).built().featureIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class taken second grants its first level's features after the first class's answers`() {
        // Given: the fighter pregen's first answers given at a Rogue level, then two Fighter levels
        val build = buildOf(
            abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
            listOf(level(ROGUE, skills(Skill.Perception), feats(DEFENSE), feats(ALERT)), level(FIGHTER), level(FIGHTER)),
        ).built()
        val expected = listOf(
            "human-traits", "savage-attacker", "sneak-attack", "defense", "alert", "second-wind", "action-surge",
            "tactical-mind",
        ).map(::featureId)

        // When
        val actual = build.featureIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature two classes grant is had once, where it was first granted`() {
        // Given
        val build = buildOf(levels = levelsIn(FIGHTER to 1, A_WINDY_CLASS to 1)).built()
        val expected = listOf("human-traits", "savage-attacker", "second-wind").map(::featureId)

        // When
        val actual = build.featureIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level one fighter has two uses of second wind and no action surge`() {
        // Given
        val expected = mapOf(SECOND_WIND_USES to 2)

        // When
        val actual = fighterPregen(1).built().scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two fighter's table adds one action surge`() {
        // Given
        val expected = mapOf(SECOND_WIND_USES to 2, ACTION_SURGE_USES to 1)

        // When
        val actual = fighterPregen(2).built().scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level four fighter's table gives a third use of second wind`() {
        // Given
        val expected = mapOf(SECOND_WIND_USES to 3, ACTION_SURGE_USES to 1)

        // When
        val actual = fighterPregenWith(CHAMPION, fighterLevels = 4).built().scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number given by the class of a later level replaces the one given before`() {
        // Given
        val expected = mapOf(SECOND_WIND_USES to 9)

        // When
        val actual = buildOf(levels = levelsIn(FIGHTER to 1, A_WINDY_CLASS to 1)).built().scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class taken first gives way to the number of a class taken after it`() {
        // Given
        val expected = mapOf(SECOND_WIND_USES to 2, ACTION_SURGE_USES to 1)

        // When
        val actual = buildOf(levels = levelsIn(A_WINDY_CLASS to 1, FIGHTER to 2)).built().scaling

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class keeps the features each level granted it as given`() {
        // Given: Second Wind at level 1, then a feature added after the class is made
        val atFirst = mutableListOf<Feature>(SECOND_WIND)
        val characterClass = characterClass("test:class/granting-at-first", grants = mapOf(Level.of(1) to atFirst))
        atFirst += Feature(featureId("defense"), "Defense", emptyList(), null, emptyList())
        val expected = listOf(SECOND_WIND.id)

        // When
        val actual = characterClass.grantsAt(Level.of(1)).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class keeps the scaling numbers each level gave it as given`() {
        // Given: secondWind 2 at level 1, then actionSurge added after the class is made
        val atFirst = mutableMapOf(SECOND_WIND_USES to 2)
        val characterClass = characterClass("test:class/scaling-at-first", scaling = mapOf(Level.of(1) to atFirst))
        atFirst[ACTION_SURGE_USES] = 1
        val expected = mapOf(SECOND_WIND_USES to 2)

        // When
        val actual = characterClass.scalingAt(Level.of(1))

        // Then
        assertEquals(expected, actual)
    }
}
