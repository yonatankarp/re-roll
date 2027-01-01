package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.AbilityScores
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.characterClass
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.increase
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.feature.ABILITY_SCORE_IMPROVEMENT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.Feat
import com.yonatankarp.reroll.dnd.feature.GENERAL_FEATS
import com.yonatankarp.reroll.dnd.feature.GRAPPLER
import com.yonatankarp.reroll.dnd.progression.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What a level's feat asks once taken: its Ability Score Increase, one +1 at a time, twice for Ability Score
// Improvement and once for a half-feat as Grappler; a feat with none asks nothing more. An increase with no ability
// below 20 to raise is passed over, so the level never waits on a choice offering nothing. The increases come straight
// after the feat, before the level's other picks, as a weapon's mastery.
class LevelFeatAskedTest {
    // A class whose fourth level asks a general feat, then a weapon's mastery, as the Fighter's.
    private val aClassImprovingThenMastering = characterClass(
        "srd52:class/fighter",
        choices = mapOf(
            Level.of(4) to listOf(CharacterClass.Choice.GeneralFeat(GENERAL_FEATS), CharacterClass.Choice.WeaponMastery(1)),
        ),
        primaryAbilities = listOf(Ability.Strength),
    )

    // A class whose fourth level asks a general feat of [feats], as the Fighter's Ability Score Improvement.
    private fun aClassImprovingAt4(vararg feats: Feat) = characterClass(
        "srd52:class/fighter",
        choices = mapOf(Level.of(4) to listOf(CharacterClass.Choice.GeneralFeat(feats.toList()))),
        primaryAbilities = listOf(Ability.Strength),
    )

    // The choice and its pick from 0 the fourth level asks next, [answered] given there, of a hero on [base] scores.
    private fun nextAsked(
        characterClass: CharacterClass,
        vararg answered: CharacterBuild.Answer,
        base: AbilityScores = abilityScores(strength = 13),
    ): Pair<CharacterClass.Choice, Int>? =
        THE_RULEBOOK_WITH_COMPANIONS.nextPick(characterClass, Level.of(4), answered.toList()) { some ->
            buildOf(base, levels = levels(characterClass, 3) + level(characterClass, *some.toTypedArray())).built()
        }?.let { it.choice to it.nth }

    @Test
    fun `the fourth level asks its feat first`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())
        val expected = CharacterClass.Choice.GeneralFeat(GENERAL_FEATS) to 0

        // When
        val actual = nextAsked(improving)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability score improvement taken asks its first increase`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())
        val expected = CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT) to 0

        // When
        val actual = nextAsked(improving, feats(ABILITY_SCORE_IMPROVEMENT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability score improvement asks a second increase after the first`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())
        val expected = CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT) to 1

        // When
        val actual = nextAsked(improving, feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability score improvement asks nothing after its two increases`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())

        // When
        val actual = nextAsked(
            improving, feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1), increase(Ability.Strength to 1),
        )

        // Then
        assertNull(actual)
    }

    @Test
    fun `grappler asks nothing after its one increase`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())

        // When
        val actual = nextAsked(improving, feats(GRAPPLER), increase(Ability.Dexterity to 1))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a feat with no increase asks nothing more`() {
        // Given
        val improving = aClassImprovingAt4(DEFENSE)

        // When
        val actual = nextAsked(improving, feats(DEFENSE))

        // Then
        assertNull(actual)
    }

    @Test
    fun `ability score improvement asks no increase of a hero with every ability at 20`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())

        // When
        val actual = nextAsked(improving, feats(ABILITY_SCORE_IMPROVEMENT), base = abilityScores(20, 20, 20, 20, 20, 20))

        // Then
        assertNull(actual)
    }

    @Test
    fun `ability score improvement asks no second increase once the one ability below 20 reaches it`() {
        // Given
        val improving = aClassImprovingAt4(*GENERAL_FEATS.toTypedArray())

        // When
        val actual = nextAsked(
            improving, feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1), base = abilityScores(19, 20, 20, 20, 20, 20),
        )

        // Then
        assertNull(actual)
    }

    @Test
    fun `ability score improvement asks its increase before the mastery the level asks after the feat`() {
        // Given
        val expected = CharacterClass.Choice.AbilityIncrease(ABILITY_SCORE_IMPROVEMENT) to 0

        // When
        val actual = nextAsked(aClassImprovingThenMastering, feats(ABILITY_SCORE_IMPROVEMENT))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mastery the level asks after the feat comes once both increases are taken`() {
        // Given
        val expected = CharacterClass.Choice.WeaponMastery(1) to 0

        // When
        val actual = nextAsked(
            aClassImprovingThenMastering, feats(ABILITY_SCORE_IMPROVEMENT), increase(Ability.Strength to 1), increase(Ability.Strength to 1),
        )

        // Then
        assertEquals(expected, actual)
    }
}
