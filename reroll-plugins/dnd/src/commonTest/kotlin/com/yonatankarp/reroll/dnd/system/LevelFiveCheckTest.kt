package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.expertise
import com.yonatankarp.reroll.dnd.character.feats
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import kotlin.test.Test
import kotlin.test.assertEquals

// The fighter and the rogue pregens taken to level 5 with no answers past the first level: a proficiency bonus of +3.
// Each check succeeds, as a failing one would bring in the fighter's Tactical Mind, not played yet.

private val FIGHTER_AT_5 = pregen(
    "fighter",
    "Human Fighter",
    buildOf(
        abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
        listOf(level(FIGHTER, skills(Skill.Perception, Skill.Survival), feats(DEFENSE), skills(Skill.Insight))) +
            levels(FIGHTER, 4),
    ).built(),
    "longsword", "shortbow", "chain-mail", "shield",
)

private val ROGUE_AT_5 = pregen(
    "rogue",
    "Human Rogue",
    buildOf(
        abilityScores(8, 15, 13, 12, 14, 10), CRIMINAL, mapOf(Ability.Dexterity to 2, Ability.Constitution to 1),
        listOf(
            level(
                ROGUE,
                skills(Skill.Perception, Skill.Acrobatics, Skill.Deception, Skill.Investigation),
                expertise(Skill.Stealth, Skill.Perception),
                skills(Skill.Insight),
            ),
        ) + levels(ROGUE, 4),
    ).built(),
    "shortsword", "shortbow", "leather-armor", "thieves-tools",
)

private fun at5(pregen: Pregen) = aRunAs(pregen, DndSystem(rulebookOf(pregen)))

class LevelFiveCheckTest {
    @Test
    fun `the fighter at level 5 adds a proficiency bonus of 3 to perception`() {
        // Given
        val fighter = at5(FIGHTER_AT_5)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 8, total = 12)), listOf(d20(8)))

        // When
        val actual = checked(fighter, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-3")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter at level 5 adds a proficiency bonus of 3 to athletics`() {
        // Given
        val fighter = at5(FIGHTER_AT_5)
        val expected = Checked(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 8, total = 14)), listOf(d20(8)))

        // When
        val actual = checked(fighter, ATHLETICS_TO_FORCE_THE_DOOR, "check-3")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue at level 5 doubles a proficiency bonus of 3 on perception`() {
        // Given
        val rogue = at5(ROGUE_AT_5)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 6, total = 14)), listOf(d20(6)))

        // When
        val actual = checked(rogue, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue at level 5 doubles a proficiency bonus of 3 on stealth`() {
        // Given
        val rogue = at5(ROGUE_AT_5)
        val stealth = DndCheck.OfSkill(Skill.Stealth, Dc.of(15))
        val expected = Checked(SUCCESS, listOf(rolled(stealth, natural = 6, total = 15)), listOf(d20(6)))

        // When
        val actual = checked(rogue, stealth, "check-2")

        // Then
        assertEquals(expected, actual)
    }
}
