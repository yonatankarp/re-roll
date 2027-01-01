package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Pick
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.GRAPPLER
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion's level feat and its increase are drawn from no dice: Ability Score Improvement over a half-feat, listed
// after it, and the ability its class needs most among those offered, the Fighter's Strength then Dexterity. The
// player's suggestion is the same.
class CompanionFeatPolicyTest {
    private val feats = PickAhead(
        Level.of(4), CharacterClass.Choice.GeneralFeat(listOf(GRAPPLER, ABILITY_SCORE_IMPROVEMENT)), 0,
        listOf(GRAPPLER, ABILITY_SCORE_IMPROVEMENT).map(Pick::GeneralFeat), buildOf().built(),
    )

    private fun increasesOf(vararg offered: Ability) = PickAhead(
        Level.of(4), CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT), 0,
        offered.map(Pick::Increase), buildOf().built(),
    )

    @Test
    fun `a companion takes ability score improvement over grappler, drawing no die`() {
        // Given
        val expected = Pick.GeneralFeat(ABILITY_SCORE_IMPROVEMENT)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.policyPick(feats, FIGHTER, ScriptedDice(emptyList()))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter companion raises strength first`() {
        // Given
        val expected = Pick.Increase(Ability.Strength)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.policyPick(
            increasesOf(Ability.Dexterity, Ability.Constitution, Ability.Strength), FIGHTER, ScriptedDice(emptyList()),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter companion whose strength is not offered raises dexterity`() {
        // Given
        val expected = Pick.Increase(Ability.Dexterity)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.policyPick(
            increasesOf(Ability.Constitution, Ability.Dexterity, Ability.Intelligence), FIGHTER, ScriptedDice(emptyList()),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player is suggested ability score improvement too`() {
        // Given
        val expected = Pick.GeneralFeat(ABILITY_SCORE_IMPROVEMENT)

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.recommended(feats, FIGHTER)

        // Then
        assertEquals(expected, actual)
    }
}
