package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.SAVAGE_ATTACKER
import com.yonatankarp.reroll.dnd.feature.THAUMATURGE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What each answer adds to what a build folds together over all its answers. One test for each kind; the ability
// increases add to none of it, since the build reads them with their cap by their kind.

private val A_LONGSWORD = requireNotNull(ContentId.parse("srd52:weapon/longsword"))

class AnswerSummaryTest {
    @Test
    fun `skills add the skills it is proficient in`() {
        // Given
        val expected = AnswerSummary(skills = setOf(Skill.Athletics, Skill.Perception))

        // When
        val actual = CharacterBuild.Answer.Skills(setOf(Skill.Athletics, Skill.Perception)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `expertise adds its skills both as proficient and as expertise`() {
        // Given
        val expected = AnswerSummary(skills = setOf(Skill.Stealth), expertise = setOf(Skill.Stealth))

        // When
        val actual = CharacterBuild.Answer.Expertise(setOf(Skill.Stealth)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `spells add the spells learned or prepared`() {
        // Given
        val expected = AnswerSummary(spells = listOf(BLESS, CURE_WOUNDS))

        // When
        val actual = CharacterBuild.Answer.Spells(listOf(BLESS, CURE_WOUNDS)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass adds the subclass chosen`() {
        // Given
        val expected = AnswerSummary(subclass = CHAMPION)

        // When
        val actual = CharacterBuild.Answer.Subclass(CHAMPION).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `feats add the feats taken`() {
        // Given
        val expected = AnswerSummary(feats = listOf(TWO_WEAPON_FIGHTING, SAVAGE_ATTACKER))

        // When
        val actual = CharacterBuild.Answer.Feats(listOf(TWO_WEAPON_FIGHTING, SAVAGE_ATTACKER)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a variant adds the variant picked`() {
        // Given
        val expected = AnswerSummary(variant = THAUMATURGE)

        // When
        val actual = CharacterBuild.Answer.Variant(THAUMATURGE).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation adds the invocation taken`() {
        // Given
        val expected = AnswerSummary(invocation = TAKING_PACT_OF_THE_TOME)

        // When
        val actual = CharacterBuild.Answer.Invocation(TAKING_PACT_OF_THE_TOME).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lineage adds the lineage picked`() {
        // Given
        val expected = AnswerSummary(lineage = WOOD_ELF)

        // When
        val actual = CharacterBuild.Answer.Lineage(WOOD_ELF).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell ability adds the ability its species' spells are cast with`() {
        // Given
        val expected = AnswerSummary(spellAbility = Ability.Charisma)

        // When
        val actual = CharacterBuild.Answer.SpellAbility(Ability.Charisma).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `weapon mastery adds the weapons whose mastery it uses`() {
        // Given
        val expected = AnswerSummary(weapons = setOf(A_LONGSWORD))

        // When
        val actual = CharacterBuild.Answer.WeaponMastery(setOf(A_LONGSWORD)).summary

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ability increases add none of it`() {
        // Given
        val expected = AnswerSummary()

        // When
        val actual = CharacterBuild.Answer.Abilities(mapOf(Ability.Strength to 2), CharacterBuild.Answer.Abilities.Cap.Twenty).summary

        // Then
        assertEquals(expected, actual)
    }
}
