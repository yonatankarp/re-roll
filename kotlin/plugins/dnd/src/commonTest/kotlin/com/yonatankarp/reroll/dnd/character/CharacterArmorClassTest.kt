package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.ALERT
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterArmorClassTest {
    private fun theFighterWith(vararg levels: CharacterBuild.LevelEntry) = Character(
        buildOf(abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Strength to 2, Constitution to 1), levels.toList())
            .built(),
        HUMAN,
        listOf(chainMail),
    )

    @Test
    fun `the fighter in chain mail with a shield and the defense style has armor class nineteen`() {
        // Given: chain mail 16, a shield 2, Defense 1
        val expected = 19

        // When
        val actual = theFighter().armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level three the fighter keeps armor class nineteen`() {
        // Given
        val expected = 19

        // When
        val actual = theFighter(level = 3).armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense adds to light armour as to heavy`() {
        // Given: leather 11 plus a Dexterity modifier of 1, and Defense 1
        val fighter = theFighter(gear = listOf(leather))
        val expected = 13

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense adds nothing to a shield without armour`() {
        // Given: 10 plus a Dexterity modifier of 1, and a shield 2
        val fighter = theFighter(gear = listOf(longsword, shield))
        val expected = 13

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing on a character has ten plus its dexterity modifier`() {
        // Given
        val fighter = theFighter(gear = emptyList())
        val expected = 11

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense answered at two levels adds once`() {
        // Given: chain mail 16 and Defense 1, the style answered at level 1 and again at level 2
        val fighter = theFighterWith(
            level(FIGHTER, skills(Perception, Survival), feats(DEFENSE), skills(Insight)),
            level(FIGHTER, feats(DEFENSE)),
        )
        val expected = 17

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense answered at a later level counts`() {
        // Given: chain mail 16 and Defense 1, answered at level 2 only
        val fighter = theFighterWith(
            level(FIGHTER, skills(Perception, Survival), skills(Insight)),
            level(FIGHTER, feats(DEFENSE)),
        )
        val expected = 17

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense counts after another feat in the same answer`() {
        // Given: chain mail 16, Alert then Defense answered together
        val fighter = theFighterWith(
            level(FIGHTER, skills(Perception, Survival), feats(ALERT, DEFENSE), skills(Insight)),
        )
        val expected = 17

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `defense counts before another feat in the same answer`() {
        // Given: chain mail 16, Defense then Alert answered together
        val fighter = theFighterWith(
            level(FIGHTER, skills(Perception, Survival), feats(DEFENSE, ALERT), skills(Insight)),
        )
        val expected = 17

        // When
        val actual = fighter.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter level trains the rogue with shields`() {
        // Given: chain mail 16 and a shield 2, the rogue's Dexterity left out
        val rogue = theRogueWithAFighterLevel(listOf(longsword, chainMail, shield))
        val expected = 18

        // When
        val actual = rogue.armorClass

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue level leaves the fighter its training with shields`() {
        // Given: one Fighter level then one Rogue level, in chain mail with a shield
        val character = theFighterThenRogue(listOf(chainMail, shield, longsword))
        val expected = 19

        // When
        val actual = character.armorClass

        // Then
        assertEquals(expected, actual)
    }
}
