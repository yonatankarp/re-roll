package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The dice a companion is made with among all nine species: its species among nine, then after its first level's
// picks, those its species and origin feats ask, each among what it may still take.
class OriginDrawsTest {
    @Test
    fun `a human draws a skill among those left, an origin feat among the five its background leaves, then Skilled's three skills`() {
        // Given
        val expected = rollsOf(
            "1/4 6/9 2/4 0/1 0/1 0/1 0/1 0/1 0/1 1/8 0/7 1/2 1/2 0/1 33/36 13/14 4/5 11/13 2/12 3/11",
        )

        // When
        val actual = drawsMakingTheAllyOn("comp-6", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a human whose origin feat asks nothing draws no more after it`() {
        // Given
        val expected = rollsOf("2/4 6/9 0/4 0/1 0/1 0/1 0/1 0/1 0/1 3/9 5/8 4/7 4/6 0/6 0/5 1/2 0/1 11/12 2/5")

        // When
        val actual = drawsMakingTheAllyOn("comp-11", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf whose background's feat is Skilled draws Skilled's three skills after its species' choices`() {
        // Given
        val expected = rollsOf(
            "2/4 0/1 0/4 0/1 0/1 0/1 0/1 0/1 0/1 8/9 5/8 1/7 5/6 4/6 0/5 0/2 0/1 0/3 0/1 0/1 8/11 9/10 5/9",
        )

        // When
        val actual = drawsMakingTheAllyOn("comp-0", THE_RULES_WITH_SKILLED_ACOLYTE_ELVES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf draws its lineage among three, a Keen Senses skill among those left, and its spell ability among one`() {
        // Given
        val expected = rollsOf("3/4 2/9 2/4 0/1 0/1 0/1 0/1 0/1 0/1 0/5 1/4 0/2 0/1 0/4 2/3 0/2 0/1 2/3 0/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-5", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an elf proficient in every Keen Senses skill passes over it without a draw`() {
        // Given
        val fightingElves = DndSystem(aRulebookWithCompanions(classes = listOf(FIGHTER), species = listOf(ELF)))
        val expected = rollsOf("0/1 0/1 0/4 0/1 0/1 0/1 0/1 0/1 0/1 7/8 6/7 0/2 0/2 0/1 12/36 1/3 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-95", fightingElves)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a gnome draws its lineage among two and its spell ability among one`() {
        // Given
        val expected = rollsOf("2/4 3/9 3/4 0/1 0/1 0/1 0/1 0/1 0/1 2/8 5/7 2/6 3/5 4/6 4/5 0/2 0/1 0/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-2", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dragonborn draws its ancestry among ten and no spell ability`() {
        // Given
        val expected = rollsOf("1/4 0/9 0/4 0/1 0/1 0/1 0/1 0/1 0/1 3/8 0/7 1/2 0/2 0/1 17/36 7/10")

        // When
        val actual = drawsMakingTheAllyOn("comp-12", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goliath draws its giant ancestry among six`() {
        // Given
        val expected = rollsOf("2/4 4/9 2/4 0/1 0/1 0/1 0/1 0/1 0/1 5/10 5/9 6/8 6/7 0/6 0/5 1/2 0/1 1/6")

        // When
        val actual = drawsMakingTheAllyOn("comp-20", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dwarf draws nothing after its first level's picks`() {
        // Given
        val expected = rollsOf("2/4 1/9 0/4 0/1 0/1 0/1 0/1 0/1 0/1 8/9 5/8 1/7 5/6 4/6 0/5 0/2 0/1")

        // When
        val actual = drawsMakingTheAllyOn("comp-0", THE_RULES_WITH_EVERY_SPECIES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `five companions made one after another each draw what their species and origin feats ask`() {
        // Given
        val companions = listOf("a1", "a2", "a3", "a4", "a5").map { aCompanionSettingOut(ActorId(it)) }
        val expected = rollsOf(
            "0/4 2/9 3/4 0/1 0/1 0/1 0/1 0/1 0/1 2/5 2/4 0/1 4/5 1/4 2/3 1/2 0/1 " +
                "2/3 0/3 0/1 0/3 7/9 3/4 0/1 0/1 0/1 0/1 0/1 0/1 0/7 2/6 0/2 0/2 0/1 " +
                "8/36 0/2 4/9 1/4 0/1 0/1 0/1 0/1 0/1 0/1 5/8 2/7 3/6 1/5 3/6 3/5 0/2 " +
                "0/1 1/6 0/1 7/9 3/4 0/1 0/1 0/1 0/1 0/1 0/1 2/7 1/6 0/2 0/1 2/4 1/3 " +
                "0/2 0/1 0/4 3/9 2/4 0/1 0/1 0/1 0/1 0/1 0/1 3/4 0/3 0/1 2/5 0/4 0/3 " +
                "1/2 0/1 1/2 0/1",
        )

        // When
        val actual = aPartySetOut("five", *companions.toTypedArray(), rules = THE_RULES_WITH_EVERY_SPECIES).second.rolls

        // Then
        assertEquals(expected, actual)
    }
}
