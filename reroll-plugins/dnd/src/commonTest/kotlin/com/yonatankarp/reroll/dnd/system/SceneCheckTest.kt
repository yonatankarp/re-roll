package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The scenes' checks made by each pregen once chosen: one d20 and the character's bonus for the check, a success at
// the DC or above, and a failure that gives the GM an opening. Every expected roll is what the seed named gives.

private val GM_OPPORTUNITY = Occurrence.Told(NarrativeEvent.GmOpportunity)

class SceneCheckTest {
    @Test
    fun `the fighter spots the ambush on exactly the DC`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 9, total = 12)), listOf(d20(9)))

        // When
        val actual = checked(fighter, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-6")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter one short of the DC fails and gives the GM an opening`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 8, total = 11), GM_OPPORTUNITY), listOf(d20(8)))

        // When
        val actual = checked(fighter, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-3")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's expertise doubles the proficiency bonus on perception`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 6, total = 12)), listOf(d20(6)))

        // When
        val actual = checked(rogue, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-2")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric adds its wisdom and proficiency to perception`() {
        // Given
        val cleric = aRunAs(SRD_CLERIC)
        val expected = Checked(SUCCESS, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 7, total = 12)), listOf(d20(7)))

        // When
        val actual = checked(cleric, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-10")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard adds its wisdom and proficiency to perception`() {
        // Given
        val wizard = aRunAs(SRD_WIZARD)
        val expected =
            Checked(FAILURE, listOf(rolled(PERCEPTION_TO_SPOT_THE_AMBUSH, natural = 8, total = 11), GM_OPPORTUNITY), listOf(d20(8)))

        // When
        val actual = checked(wizard, PERCEPTION_TO_SPOT_THE_AMBUSH, "check-5")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter is proficient in athletics from the soldier's background`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = Checked(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 8, total = 13)), listOf(d20(8)))

        // When
        val actual = checked(fighter, ATHLETICS_TO_FORCE_THE_DOOR, "check-3")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue without athletics takes its strength's penalty alone`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE)
        val expected =
            Checked(FAILURE, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 13, total = 12), GM_OPPORTUNITY), listOf(d20(13)))

        // When
        val actual = checked(rogue, ATHLETICS_TO_FORCE_THE_DOOR, "check-14")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric adds a little strength to athletics`() {
        // Given
        val cleric = aRunAs(SRD_CLERIC)
        val expected = Checked(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 13, total = 14)), listOf(d20(13)))

        // When
        val actual = checked(cleric, ATHLETICS_TO_FORCE_THE_DOOR, "check-14")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard forces the door on exactly the DC`() {
        // Given
        val wizard = aRunAs(SRD_WIZARD)
        val expected = Checked(SUCCESS, listOf(rolled(ATHLETICS_TO_FORCE_THE_DOOR, natural = 14, total = 13)), listOf(d20(14)))

        // When
        val actual = checked(wizard, ATHLETICS_TO_FORCE_THE_DOOR, "check-7")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric is proficient in persuasion`() {
        // Given
        val cleric = aRunAs(SRD_CLERIC)
        val expected = Checked(SUCCESS, listOf(rolled(PERSUASION_TO_CHARM_THE_PEDDLER, natural = 7, total = 10)), listOf(d20(7)))

        // When
        val actual = checked(cleric, PERSUASION_TO_CHARM_THE_PEDDLER, "check-10")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter persuades with its bare charisma`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = Checked(FAILURE, listOf(rolled(PERSUASION_TO_CHARM_THE_PEDDLER, natural = 9, total = 9), GM_OPPORTUNITY), listOf(d20(9)))

        // When
        val actual = checked(fighter, PERSUASION_TO_CHARM_THE_PEDDLER, "check-6")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain ability check adds no proficiency even with a skill of that ability`() {
        // Given
        val rogue = aRunAs(SRD_ROGUE)
        val dexterity = DndCheck.OfAbility(Ability.Dexterity, Dc.of(10))
        val expected = Checked(SUCCESS, listOf(rolled(dexterity, natural = 10, total = 13)), listOf(d20(10)))

        // When
        val actual = checkedOn(rogue, dexterity, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain ability check takes that ability's modifier`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val intelligence = DndCheck.OfAbility(Ability.Intelligence, Dc.of(10))
        val expected =
            Checked(FAILURE, listOf(rolled(intelligence, natural = 10, total = 9), GM_OPPORTUNITY), listOf(d20(10)))

        // When
        val actual = checkedOn(fighter, intelligence, 10)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 20 is no success by itself`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val hardest = DndCheck.OfSkill(PERCEPTION_TO_SPOT_THE_AMBUSH.skill, Dc.of(30))
        val expected =
            Checked(FAILURE, listOf(rolled(hardest, natural = 20, total = 23), GM_OPPORTUNITY), listOf(d20(20)))

        // When
        val actual = checkedOn(fighter, hardest, 20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a natural 1 is no failure by itself`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val easiest = DndCheck.OfSkill(PERCEPTION_TO_SPOT_THE_AMBUSH.skill, Dc.of(1))
        val expected = Checked(SUCCESS, listOf(rolled(easiest, natural = 1, total = 4)), listOf(d20(1)))

        // When
        val actual = checkedOn(fighter, easiest, 1)

        // Then
        assertEquals(expected, actual)
    }
}
