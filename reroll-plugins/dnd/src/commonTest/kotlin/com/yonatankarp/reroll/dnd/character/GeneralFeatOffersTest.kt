package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.GRAPPLER
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

/** A fighter going up to level 4 on [base] scores, a feat taken at level 2 where the test says so. */
private fun aFourthLevelFighter(base: AbilityScores = abilityScores(strength = 13), takenAt2: CharacterBuild.Answer? = null) =
    buildOf(base = base, levels = listOf(level(FIGHTER), level(FIGHTER, *listOfNotNull(takenAt2).toTypedArray())) + levels(FIGHTER, 2))
        .built()

private fun CharacterBuild.featsOffered() =
    offered(CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), FIGHTER, Level.of(4), emptyMap())

// The feats Ability Score Improvement offers: the general feats the character may take and hasn't, Ability Score
// Improvement itself again and again; and what a feat's increase may raise, an ability below 20.
class GeneralFeatOffersTest {
    @Test
    fun `a fourth level fighter with strength 13 is offered ability score improvement and grappler`() {
        // Given
        val expected = listOf(ABILITY_SCORE_IMPROVEMENT, GRAPPLER).map(Pick::GeneralFeat)

        // When
        val actual = aFourthLevelFighter().featsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappler is left out for a fighter with neither strength nor dexterity 13`() {
        // Given
        val expected = listOf(ABILITY_SCORE_IMPROVEMENT).map(Pick::GeneralFeat)

        // When
        val actual = aFourthLevelFighter(abilityScores(strength = 12, dexterity = 12)).featsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `grappler taken once is not offered again`() {
        // Given
        val expected = listOf(ABILITY_SCORE_IMPROVEMENT).map(Pick::GeneralFeat)

        // When
        val actual = aFourthLevelFighter(takenAt2 = feats(GRAPPLER)).featsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability score improvement taken once is offered again`() {
        // Given
        val expected = listOf(ABILITY_SCORE_IMPROVEMENT, GRAPPLER).map(Pick::GeneralFeat)

        // When
        val actual = aFourthLevelFighter(takenAt2 = feats(ABILITY_SCORE_IMPROVEMENT)).featsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability score improvement raises any ability below 20, in the abilities' order`() {
        // Given
        val fighter = aFourthLevelFighter(abilityScores(strength = 20, dexterity = 19))
        val expected = listOf(Ability.Dexterity, Ability.Constitution, Ability.Intelligence, Ability.Wisdom, Ability.Charisma)
            .map(Pick::Increase)

        // When
        val actual = fighter.offered(CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT), FIGHTER, Level.of(4), emptyMap())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ability raised to 20 by the first increase is not offered for the second`() {
        // Given
        val fighter = buildOf(
            base = abilityScores(strength = 19, dexterity = 19),
            levels = levels(FIGHTER, 3) + level(FIGHTER, feats(GRAPPLER), increase(Ability.Dexterity to 1)),
        ).built()
        val expected = listOf(Ability.Strength).map(Pick::Increase)

        // When
        val actual = fighter.offered(CharacterClass.Choice.AbilityIncrease(GRAPPLER), FIGHTER, Level.of(4), emptyMap())

        // Then
        assertEquals(expected, actual)
    }
}
