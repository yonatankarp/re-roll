package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.D20Face
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.conditionFrom
import kotlin.test.Test
import kotlin.test.assertEquals

// Reliable Talent on the made-up fighter of HandyFixture: a d20 showing 9 or less counts as 10 on a check with a skill
// or a tool it is proficient with. Wisdom +1 and proficiency +2 make its Perception +3; its Arcana is -1.

private val RELIABLE = Feature(
    featureId("reliable-talent"), "Reliable Talent", listOf(Passive.CheckFloor(D20Face.of(10))), null, emptyList(),
)

private fun aReliableFighter(): DndState = aFighterWith(RELIABLE)

class ReliableTalentTest {
    @Test
    fun `a 9 counts as 10 on a check with a skill it has`() {
        // Given
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_AT_13, natural = 9, total = 13, counted = 10)), listOf(d20(9)))

        // When
        val actual = checkedOn(aReliableFighter(), PERCEPTION_AT_13, 9)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 10 counts as it shows`() {
        // Given
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_AT_13, natural = 10, total = 13)), listOf(d20(10)))

        // When
        val actual = checkedOn(aReliableFighter(), PERCEPTION_AT_13, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a low roll on a check with a skill it lacks counts as it shows`() {
        // Given
        val expected = rolled(ARCANA_AT_5, natural = 9, total = 8)

        // When
        val actual = checkedOn(aReliableFighter(), ARCANA_AT_5, 9).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a low roll on a check of an ability alone counts as it shows`() {
        // Given
        val expected = rolled(WISDOM_AT_5, natural = 9, total = 10)

        // When
        val actual = checkedOn(aReliableFighter(), WISDOM_AT_5, 9).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with disadvantage the lower die is the one that counts as 10`() {
        // Given
        val poisoned = aReliableFighter().withPlayer { it.copy(effects = listOf(conditionFrom(Condition.Poisoned))) }
        val expected = rolled(PERCEPTION_AT_13, natural = 4, total = 13, setAside = 15, counted = 10)

        // When
        val actual = checkedOn(poisoned, PERCEPTION_AT_13, 15, 4).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter without the talent keeps the 9 it rolled`() {
        // Given
        val expected = rolled(PERCEPTION_AT_13, natural = 9, total = 12)

        // When
        val actual = checkedOn(aRunAs(SRD_FIGHTER), PERCEPTION_AT_13, 9).events.first()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check the 10 makes rolls no d10 and spends no use of second wind`() {
        // Given: the 4 alone would fail by 6, which Tactical Mind's d10 could make good
        val fighter = aFighterWith(RELIABLE, level = 2)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_AT_13, natural = 4, total = 13, counted = 10)), listOf(d20(4)))

        // When
        val actual = checkedOn(fighter, PERCEPTION_AT_13, 4, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check the 10 makes is certain`() {
        // Given
        val run = aReliableFighter()
        val expected = 1.0

        // When
        val actual = run.player.checkChance(PERCEPTION_AT_13, run, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check the 10 fails by 1 is as likely as without the talent`() {
        // Given: 11 to 20 of a d20 with +3 reach 14
        val run = aReliableFighter()
        val expected = 0.5

        // When
        val actual = run.player.checkChance(DndCheck.OfSkill(Skill.Perception, Dc.of(14)), run, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}

private val PERCEPTION_AT_13 = DndCheck.OfSkill(Skill.Perception, Dc.of(13))
private val ARCANA_AT_5 = DndCheck.OfSkill(Skill.Arcana, Dc.of(5))
private val WISDOM_AT_5 = DndCheck.OfAbility(Ability.Wisdom, Dc.of(5))
