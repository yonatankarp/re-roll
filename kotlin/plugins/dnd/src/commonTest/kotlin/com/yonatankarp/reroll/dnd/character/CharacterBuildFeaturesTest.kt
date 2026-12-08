package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals

class CharacterBuildFeaturesTest {
    @Test
    fun `skills answered with expertise are the builds expertise`() {
        // Given
        val expected = setOf(Skill.Stealth, Skill.Perception)

        // When
        val actual = roguePregen(1).built().expertise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `expertise answered at a later level counts`() {
        // Given: the fighter pregen, then a Rogue level answering expertise in Stealth
        val build = buildOf(
            abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
            listOf(
                level(FIGHTER, skills(Skill.Perception, Skill.Survival), skills(Skill.Insight)),
                level(ROGUE, expertise(Skill.Stealth)),
            ),
        ).built()
        val expected = setOf(Skill.Stealth)

        // When
        val actual = build.expertise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill answered with expertise is a proficient skill too`() {
        // Given: the rogue with its expertise in History and Athletics, which nothing else gives it
        val build = buildOf(
            abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1),
            listOf(
                level(
                    ROGUE,
                    skills(Skill.Perception, Skill.Acrobatics, Skill.Deception, Skill.Investigation),
                    expertise(Skill.History, Skill.Athletics),
                    skills(Skill.Insight),
                ),
            ),
        ).built()
        val expected = setOf(
            Skill.SleightOfHand, Skill.Stealth, Skill.Perception, Skill.Acrobatics, Skill.Deception,
            Skill.Investigation, Skill.History, Skill.Athletics, Skill.Insight,
        )

        // When
        val actual = build.skills

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a build with no expertise answered has none`() {
        // Given
        val expected = emptySet<Skill>()

        // When
        val actual = fighterPregen(3).built().expertise

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feat answered gives the build what its features do`() {
        // Given: the human's Resourceful, then the Soldier's Savage Attacker, then the fighter's Defense, then Alert
        val expected = listOf(
            Passive.InspirationAfterRest(Rest.Long), Passive.SavageAttacker, Passive.ArmorClassInArmor(1),
            Passive.ProficiencyToInitiative, Passive.InitiativeSwap,
        )

        // When
        val actual = fighterPregen(1).built().passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each class is listed once in the order first taken`() {
        // Given
        val build = buildOf(levels = listOf(level(ROGUE), level(FIGHTER), level(FIGHTER))).built()
        val expected = listOf(ROGUE.id, FIGHTER.id)

        // When
        val actual = build.classes.map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class taken again after another keeps the place it was first taken in`() {
        // Given
        val build = buildOf(levels = listOf(level(ROGUE), level(FIGHTER), level(ROGUE))).built()
        val expected = listOf(ROGUE.id, FIGHTER.id)

        // When
        val actual = build.classes.map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
