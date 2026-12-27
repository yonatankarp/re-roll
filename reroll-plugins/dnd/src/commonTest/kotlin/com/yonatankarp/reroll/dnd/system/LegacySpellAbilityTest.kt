package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.Character
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.TIEFLING
import com.yonatankarp.reroll.dnd.character.WIZARD
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.GUIDING_BOLT
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import kotlin.test.Test
import kotlin.test.assertEquals

// A tiefling of the infernal legacy made on the sheet casts its legacy's Fire Bolt with the ability chosen for its
// species' spells, though its class casts with another, and its class's spells with its class's: its attack bonus and
// its save DC alike.
class LegacySpellAbilityTest {
    private val infernal = "pick:tiefling-lineage=srd52:feature/tiefling-infernal-legacy"

    /** The attack bonus [spell] is cast with by the hero the player makes with [answers], on every species. */
    private fun attackBonusOf(spell: Spell, vararg answers: String): Int? {
        val hero = theHeroMadeBy(*answers, rules = THE_RULES_WITH_EVERY_SPECIES)
        return Character(hero.build, emptyList()).actions.find { it.id == KnownAction.Id.Cast(spell.id) }?.attack?.bonus
    }

    /** The spell save DC [spell] is cast with by the hero the player makes with [answers], on every species. */
    private fun saveDcOf(spell: Spell, vararg answers: String): Int {
        val hero = theHeroMadeBy(*answers, rules = THE_RULES_WITH_EVERY_SPECIES)
        return thePlayer(pregen("tiefling", "Tiefling", hero.build, "dagger")).spellSaveDc(spell.id, SRD_RULEBOOK)
    }

    @Test
    fun `a tiefling wizard choosing charisma casts its Fire Bolt at save DC 10, of its charisma`() {
        // Given
        val expected = 10

        // When
        val actual = saveDcOf(FIRE_BOLT, readyHero(WIZARD), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=cha")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling cleric choosing intelligence casts its class's Guiding Bolt at save DC 13, of its wisdom`() {
        // Given
        val expected = 13

        // When
        val actual = saveDcOf(GUIDING_BOLT, readyHero(CLERIC), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=int")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling wizard choosing charisma casts its Fire Bolt with charisma, at +2`() {
        // Given
        val expected = 2

        // When
        val actual = attackBonusOf(FIRE_BOLT, readyHero(WIZARD), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=cha")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling wizard keeping intelligence casts its Fire Bolt with intelligence, at +5`() {
        // Given
        val expected = 5

        // When
        val actual = attackBonusOf(FIRE_BOLT, readyHero(WIZARD), "species:${TIEFLING.id}", infernal)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling cleric choosing intelligence casts its Fire Bolt with intelligence, at +2`() {
        // Given
        val expected = 2

        // When
        val actual = attackBonusOf(FIRE_BOLT, readyHero(CLERIC), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=int")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling cleric choosing intelligence still casts its class's Guiding Bolt with wisdom, at +5`() {
        // Given
        val expected = 5

        // When
        val actual = attackBonusOf(GUIDING_BOLT, readyHero(CLERIC), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=int")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling fighter choosing charisma casts its Fire Bolt with charisma, at +2`() {
        // Given
        val expected = 2

        // When
        val actual = attackBonusOf(FIRE_BOLT, readyHero(FIGHTER), "species:${TIEFLING.id}", infernal, "pick:tiefling-spellcasting=cha")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a tiefling fighter keeps its recommended wisdom for its Fire Bolt, at +3`() {
        // Given
        val expected = 3

        // When
        val actual = attackBonusOf(FIRE_BOLT, readyHero(FIGHTER), "species:${TIEFLING.id}", infernal)

        // Then
        assertEquals(expected, actual)
    }
}
