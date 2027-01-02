package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.level
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.skills
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Jack of All Trades on a made-up fighter: Strength 17, Dexterity 13, Intelligence 8, Wisdom 12, proficient in
// Athletics, Intimidation, Perception and Survival. It adds half its proficiency bonus, rounded down, to a check with a
// skill it lacks, and to nothing else.

private val JACK_OF_ALL_TRADES =
    Feature(featureId("jack-of-all-trades"), "Jack of All Trades", listOf(Passive.HalfProficiency), null, emptyList())

/** A folk made up with Jack of All Trades as its one trait, so a fighter has it. */
private val HANDY_FOLK = Species(srdSpecies("handy-folk"), 30, listOf(JACK_OF_ALL_TRADES))

/** A run as the handy fighter at [level]. */
private fun aHandyFighter(level: Int) = aRunAs(SRD_FIGHTER).withPlayer { fighter ->
    fighter.copy(
        build = buildOf(
            abilityScores(15, 13, 14, 8, 12, 10), SOLDIER, mapOf(Ability.Strength to 2, Ability.Constitution to 1),
            listOf(level(FIGHTER, skills(Skill.Perception, Skill.Survival))) + levels(FIGHTER, level - 1),
            species = HANDY_FOLK,
        ).built(),
    )
}

private val ARCANA = DndCheck.OfSkill(Skill.Arcana, Dc.of(10))

class HalfProficiencyTest {
    @Test
    fun `a skill the character lacks adds half the proficiency bonus`() {
        // Given: Intelligence -1 and half of +2
        val expected = Checked(SUCCESS, listOf(rolled(ARCANA, natural = 11, total = 11)), listOf(d20(11)))

        // When
        val actual = checkedOn(aHandyFighter(level = 1), ARCANA, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half of a proficiency bonus of 3 is rounded down`() {
        // Given: Intelligence -1 and half of +3
        val expected = Checked(SUCCESS, listOf(rolled(ARCANA, natural = 11, total = 11)), listOf(d20(11)))

        // When
        val actual = checkedOn(aHandyFighter(level = 5), ARCANA, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half of a proficiency bonus of 4 is 2`() {
        // Given: Intelligence -1 and half of +4
        val expected = Checked(SUCCESS, listOf(rolled(ARCANA, natural = 11, total = 12)), listOf(d20(11)))

        // When
        val actual = checkedOn(aHandyFighter(level = 9), ARCANA, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill the character has adds its proficiency bonus and no half besides`() {
        // Given: Wisdom +1 and proficiency +2
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 11, total = 14)), listOf(d20(11)))

        // When
        val actual = checkedOn(aHandyFighter(level = 1), PERCEPTION_TO_SPOT_THE_AMBUSH, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check of an ability alone adds no half`() {
        // Given: Intelligence -1
        val intelligence = DndCheck.OfAbility(Ability.Intelligence, Dc.of(10))
        val expected = Checked(SUCCESS, listOf(rolled(intelligence, natural = 11, total = 10)), listOf(d20(11)))

        // When
        val actual = checkedOn(aHandyFighter(level = 1), intelligence, 11)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check with a tool the character has adds its proficiency bonus and no half for the skill it lacks`() {
        // Given: Dexterity +1 and proficiency +2
        val expected = 3

        // When
        val actual = aHandyFighter(level = 1).player.checkBonus(Ability.Dexterity, Skill.SleightOfHand, SRD_RULEBOOK, toolProficient = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `initiative gains no half`() {
        // Given: the fighter's 11 with Dexterity +1 falls behind the first goblin's 11 with 2, which a half would tie
        val run = aHandyFighter(level = 1)
        val expected = listOf(ROADSIDE_GOBLIN_1, ActorId.PLAYER, ROADSIDE_GOBLIN_2)

        // When
        val begun = THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, run, ScriptedDice(listOf(11, 11, 1))).events
        val actual = run.after(begun).combat?.order

        // Then
        assertEquals(expected, actual)
    }
}
