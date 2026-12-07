package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Intimidation
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.SleightOfHand
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.variant
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.PROTECTOR
import com.yonatankarp.reroll.dnd.spellcasting.BLESS
import com.yonatankarp.reroll.dnd.spellcasting.CURE_WOUNDS
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SACRED_FLAME
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD_OF_FAITH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import kotlin.test.Test
import kotlin.test.assertEquals

// The character a companion is made as, one class at a time: its origin, then each pick its first level asks, drawn
// among what it may still take once its earlier picks are counted.
class CompanionBuildTest {
    @Test
    fun `a rogue companion takes four skills, then two expertise among its proficient skills, then two masteries`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
            listOf(
                level(
                    ROGUE, skills(Stealth), skills(Perception), skills(Athletics), skills(SleightOfHand),
                    expertise(SleightOfHand), expertise(Insight), weaponMastery("light-crossbow"), weaponMastery("rapier"),
                ),
            ),
            species = ORC,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-0").build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cleric companion takes the one cantrip it has, four spells and the Protector order`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 13, 14, 10, 15, 12), SOLDIER, mapOf(Constitution to 2, Dexterity to 1),
            listOf(
                level(
                    CLERIC, skills(Persuasion), skills(History), spells(SACRED_FLAME), spells(BLESS),
                    spells(SHIELD_OF_FAITH), spells(CURE_WOUNDS), spells(GUIDING_BOLT), variant(PROTECTOR),
                ),
            ),
            species = ORC,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-1").build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard companion takes the two cantrips it has and four first level spells`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 13, 14, 15, 12, 10), SAGE, mapOf(Intelligence to 2, Constitution to 1),
            listOf(
                level(
                    WIZARD, skills(Nature), skills(Insight), spells(RAY_OF_FROST), spells(FIRE_BOLT), spells(SHIELD),
                    spells(MAGIC_MISSILE), spells(SLEEP), spells(MAGE_ARMOR),
                ),
            ),
            species = HALFLING,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-3").build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter companion takes a fighting style, masters the weapons it starts with, then any third`() {
        // Given
        val expected = buildOf(
            abilityScores(15, 14, 13, 8, 12, 10), CRIMINAL, mapOf(Dexterity to 2, Constitution to 1),
            listOf(
                level(
                    FIGHTER, skills(Insight), skills(Intimidation), feats(DEFENSE), weaponMastery("heavy-crossbow"),
                    weaponMastery("rapier"), weaponMastery("dart"),
                ),
            ),
            species = ORC,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-21").build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue companion may take the same expertise twice, as both are drawn among its proficient skills`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), SOLDIER, mapOf(Dexterity to 2, Constitution to 1),
            listOf(
                level(
                    ROGUE, skills(Persuasion), skills(SleightOfHand), skills(Investigation), skills(Acrobatics),
                    expertise(Investigation), expertise(Investigation), weaponMastery("rapier"),
                    weaponMastery("light-crossbow"),
                ),
            ),
            species = HALFLING,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-27").build

        // Then
        assertEquals(expected, actual)
    }
}
