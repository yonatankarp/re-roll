package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.Skill.Acrobatics
import com.yonatankarp.reroll.dnd.ability.Skill.AnimalHandling
import com.yonatankarp.reroll.dnd.ability.Skill.Athletics
import com.yonatankarp.reroll.dnd.ability.Skill.Arcana
import com.yonatankarp.reroll.dnd.ability.Skill.History
import com.yonatankarp.reroll.dnd.ability.Skill.Insight
import com.yonatankarp.reroll.dnd.ability.Skill.Intimidation
import com.yonatankarp.reroll.dnd.ability.Skill.Investigation
import com.yonatankarp.reroll.dnd.ability.Skill.Medicine
import com.yonatankarp.reroll.dnd.ability.Skill.Nature
import com.yonatankarp.reroll.dnd.ability.Skill.Perception
import com.yonatankarp.reroll.dnd.ability.Skill.Persuasion
import com.yonatankarp.reroll.dnd.ability.Skill.SleightOfHand
import com.yonatankarp.reroll.dnd.ability.Skill.Stealth
import com.yonatankarp.reroll.dnd.ability.Skill.Survival
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CHTHONIC_LEGACY
import com.yonatankarp.reroll.dnd.character.DRAGONBORN
import com.yonatankarp.reroll.dnd.character.DROW
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.FIRE_GIANT_ANCESTRY
import com.yonatankarp.reroll.dnd.character.FOREST_GNOME
import com.yonatankarp.reroll.dnd.character.GNOME
import com.yonatankarp.reroll.dnd.character.GOLIATH
import com.yonatankarp.reroll.dnd.character.HUMAN
import com.yonatankarp.reroll.dnd.character.RED_DRAGON_ANCESTRY
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.character.WOOD_ELF
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.lineage
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.spellAbility
import com.yonatankarp.reroll.dnd.character.spells
import com.yonatankarp.reroll.dnd.character.weaponMastery
import com.yonatankarp.reroll.dnd.feature.MAGIC_INITIATE_WIZARD
import com.yonatankarp.reroll.dnd.feature.SKILLED
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.RAY_OF_FROST
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import kotlin.test.Test
import kotlin.test.assertEquals

// The character a companion is made as among all nine species: its first level's picks, then those its species and
// origin feats ask, in the order asked.
class OriginBuildTest {
    @Test
    fun `a human takes a Skillful skill, Skilled by Versatile, then Skilled's three skills`() {
        // Given
        val expected = buildOf(
            abilityScores(15, 14, 13, 8, 12, 10), SAGE, mapOf(Constitution to 2, Wisdom to 1),
            listOf(
                level(
                    FIGHTER, skills(AnimalHandling), skills(Acrobatics), feats(TWO_WEAPON_FIGHTING),
                    weaponMastery("heavy-crossbow"), weaponMastery("battleaxe"), weaponMastery("war-pick"),
                    skills(Survival), feats(SKILLED), skills(SleightOfHand), skills(Insight), skills(Investigation),
                ),
            ),
            species = HUMAN,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-6", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an acolyte human takes another version of Magic Initiate by Versatile, which asks nothing more`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
            listOf(
                level(
                    ROGUE, skills(Intimidation), skills(Persuasion), skills(Perception), skills(SleightOfHand),
                    expertise(Insight), expertise(Intimidation), weaponMastery("rapier"), weaponMastery("light-crossbow"),
                    skills(Survival), feats(MAGIC_INITIATE_WIZARD),
                ),
            ),
            species = HUMAN,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-11", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf takes its lineage, a Keen Senses skill it lacks, then casts its lineage's spells with its best ability`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 13, 14, 15, 12, 10), SAGE, mapOf(Intelligence to 2, Constitution to 1),
            listOf(
                level(
                    WIZARD, skills(Insight), skills(Medicine), spells(FIRE_BOLT), spells(RAY_OF_FROST),
                    spells(MAGE_ARMOR), spells(SLEEP), spells(MAGIC_MISSILE), spells(SHIELD),
                    lineage(WOOD_ELF), skills(Perception), spellAbility(Intelligence),
                ),
            ),
            species = ELF,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-5", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf whose background's feat is Skilled answers its species' choices, then Skilled's three skills`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), A_SKILLED_ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
            listOf(
                level(
                    ROGUE, skills(Stealth), skills(Perception), skills(Athletics), skills(SleightOfHand),
                    expertise(SleightOfHand), expertise(Athletics), weaponMastery("light-crossbow"),
                    weaponMastery("rapier"), lineage(DROW), skills(Survival), spellAbility(Wisdom), skills(Nature),
                    skills(Persuasion), skills(Intimidation),
                ),
            ),
            species = ELF,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-0", THE_RULES_WITH_SKILLED_ACOLYTE_ELVES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnome takes its lineage and casts its spells with Wisdom, its best of the three`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), SOLDIER, mapOf(Dexterity to 2, Constitution to 1),
            listOf(
                level(
                    ROGUE, skills(Insight), skills(SleightOfHand), skills(Investigation), skills(Persuasion),
                    expertise(Persuasion), expertise(SleightOfHand), weaponMastery("light-crossbow"),
                    weaponMastery("rapier"), lineage(FOREST_GNOME), spellAbility(Wisdom),
                ),
            ),
            species = GNOME,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-2", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling takes its legacy and casts its spells with its best ability`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
            listOf(
                level(
                    ROGUE, skills(SleightOfHand), skills(Stealth), skills(Acrobatics), skills(Persuasion),
                    expertise(Acrobatics), expertise(SleightOfHand), weaponMastery("rapier"),
                    weaponMastery("light-crossbow"), lineage(CHTHONIC_LEGACY), spellAbility(Wisdom),
                ),
            ),
            species = TIEFLING,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-4", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dragonborn takes its ancestry`() {
        // Given
        val expected = buildOf(
            abilityScores(15, 14, 13, 8, 12, 10), ACOLYTE, mapOf(Wisdom to 2, Charisma to 1),
            listOf(
                level(
                    FIGHTER, skills(History), skills(Acrobatics), feats(TWO_WEAPON_FIGHTING),
                    weaponMastery("battleaxe"), weaponMastery("heavy-crossbow"), weaponMastery("longsword"),
                    lineage(RED_DRAGON_ANCESTRY),
                ),
            ),
            species = DRAGONBORN,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-12", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath takes its giant ancestry`() {
        // Given
        val expected = buildOf(
            abilityScores(8, 15, 14, 10, 13, 12), SAGE, mapOf(Constitution to 2, Wisdom to 1),
            listOf(
                level(
                    ROGUE, skills(Investigation), skills(Perception), skills(SleightOfHand), skills(Stealth),
                    expertise(Arcana), expertise(History), weaponMastery("rapier"), weaponMastery("light-crossbow"),
                    lineage(FIRE_GIANT_ANCESTRY),
                ),
            ),
            species = GOLIATH,
        ).built()

        // When
        val actual = theAllyMadeOn("comp-20", THE_RULES_WITH_EVERY_SPECIES).build

        // Then
        assertEquals(expected, actual)
    }
}
