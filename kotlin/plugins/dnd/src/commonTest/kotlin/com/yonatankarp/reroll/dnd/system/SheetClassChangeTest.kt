package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.WIZARD
import kotlin.test.Test
import kotlin.test.assertEquals

// Changing the class on the sheet: a new class wants its own scores and increase, a species or background still on
// the old class's recommendation follows the new one, and what the player chose stays while the rules allow it.
class SheetClassChangeTest {
    @Test
    fun `a hero built from nothing that becomes a wizard is the ready wizard, still looking at the species`() {
        // Given
        val expected = theSheetAfter(readyHero(WIZARD)).lookingAt(Sheet.Section.Species)

        // When
        val actual = theSheetAfter(BUILD_YOURSELF, "class:${WIZARD.id}")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species the player chose stays when the class changes`() {
        // Given
        val expected = Hero(
            WIZARD, ORC, SAGE, ScoreMethod.Standard, scoresOf("8/13/14/15/12/10"),
            mapOf(Intelligence to 2, Constitution to 1),
            mapOf(
                "skills" to listOf("investigation", "religion"),
                "cantrips" to listOf("srd52:spell/fire-bolt", "srd52:spell/ray-of-frost"),
                "spells" to listOf(
                    "srd52:spell/magic-missile", "srd52:spell/shield", "srd52:spell/sleep", "srd52:spell/mage-armor",
                ),
            ),
        )

        // When
        val actual = theSheetAfter(BUILD_YOURSELF, "species:${ORC.id}", "class:${WIZARD.id}").hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a background the player chose stays when the class changes, with the new class's increase`() {
        // Given
        val expected = Hero(
            CLERIC, HALFLING, CRIMINAL, ScoreMethod.Standard, scoresOf("8/13/14/10/15/12"),
            mapOf(Constitution to 2, Dexterity to 1),
            mapOf(
                "skills" to listOf("religion", "insight"),
                "cantrips" to listOf("srd52:spell/sacred-flame"),
                "spells" to listOf(
                    "srd52:spell/cure-wounds", "srd52:spell/healing-word", "srd52:spell/guiding-bolt", "srd52:spell/bless",
                ),
                "variant:srd52:feature/divine-order" to listOf("Protector"),
            ),
        )

        // When
        val actual = theSheetAfter(readyHero(WIZARD), "background:${CRIMINAL.id}", "class:${CLERIC.id}").hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the picks the new class still offers are kept in the order taken, and the rest recommended`() {
        // Given
        val expected = mapOf(
            "skills" to listOf("athletics", "acrobatics"),
            "fighting-style" to listOf("srd52:feat/defense"),
            "weapon-mastery" to listOf("srd52:item/rapier", "srd52:item/heavy-crossbow", "srd52:item/battleaxe"),
        )

        // When
        val actual = theSheetAfter(readyHero(WIZARD), "background:${CRIMINAL.id}", "class:${FIGHTER.id}").hero.picks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rogue's skills the cleric is offered stay when it becomes a cleric`() {
        // Given
        val expected = listOf("insight", "persuasion")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "class:${CLERIC.id}").hero.picks["skills"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `scores bought with points give way to the new class's standard array, still bought with points`() {
        // Given
        val expected = Hero(
            CLERIC, HALFLING, SAGE, ScoreMethod.PointBuy, scoresOf("8/13/14/10/15/12"),
            mapOf(Wisdom to 2, Constitution to 1),
            theSheetAfter(readyHero(CLERIC)).hero.picks,
        )

        // When
        val actual = theSheetAfter(
            readyHero(FIGHTER), "method:pointBuy", "scores:str=14,dex=14,con=13,int=8,wis=12,cha=10", "class:${CLERIC.id}",
        ).hero

        // Then
        assertEquals(expected, actual)
    }
}
