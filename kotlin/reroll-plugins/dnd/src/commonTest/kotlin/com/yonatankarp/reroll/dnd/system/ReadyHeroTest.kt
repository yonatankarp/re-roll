package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Dexterity
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Strength
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.CLERIC
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.SAGE
import com.yonatankarp.reroll.dnd.character.SOLDIER
import com.yonatankarp.reroll.dnd.character.WIZARD
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadyHeroTest {
    @Test
    fun `a ready fighter is a halfling soldier with the standard array by its priority and the picks a newcomer gets most from`() {
        // Given
        val expected = Hero(
            FIGHTER, HALFLING, SOLDIER, ScoreMethod.Standard, scoresOf("15/14/13/8/12/10"),
            mapOf(Strength to 2, Dexterity to 1),
            mapOf(
                "skills" to listOf("acrobatics", "perception"),
                "fighting-style" to listOf("srd52:feat/defense"),
                "weapon-mastery" to listOf("srd52:item/battleaxe", "srd52:item/heavy-crossbow", "srd52:item/blowgun"),
            ),
        )

        // When
        val actual = theSheetAfter(readyHero(FIGHTER)).hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready rogue is a halfling criminal whose skills follow dexterity first`() {
        // Given
        val expected = Hero(
            ROGUE, HALFLING, CRIMINAL, ScoreMethod.Standard, scoresOf("8/15/14/10/13/12"),
            mapOf(Dexterity to 2, Constitution to 1),
            mapOf(
                "skills" to listOf("acrobatics", "perception", "insight", "persuasion"),
                "expertise" to listOf("stealth", "acrobatics"),
                "weapon-mastery" to listOf("srd52:item/rapier", "srd52:item/light-crossbow"),
            ),
        )

        // When
        val actual = theSheetAfter(readyHero(ROGUE)).hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready cleric is a halfling sage with the spells a newcomer gets most from and the first variant`() {
        // Given
        val expected = Hero(
            CLERIC, HALFLING, SAGE, ScoreMethod.Standard, scoresOf("8/13/14/10/15/12"),
            mapOf(Wisdom to 2, Constitution to 1),
            mapOf(
                "skills" to listOf("insight", "medicine"),
                "cantrips" to listOf("srd52:spell/sacred-flame"),
                "spells" to listOf(
                    "srd52:spell/cure-wounds", "srd52:spell/healing-word", "srd52:spell/guiding-bolt", "srd52:spell/bless",
                ),
                "variant:srd52:feature/divine-order" to listOf("protector"),
            ),
        )

        // When
        val actual = theSheetAfter(readyHero(CLERIC)).hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready wizard is a halfling sage raising intelligence`() {
        // Given
        val expected = Hero(
            WIZARD, HALFLING, SAGE, ScoreMethod.Standard, scoresOf("8/13/14/15/12/10"),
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
        val actual = theSheetAfter(readyHero(WIZARD)).hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero opens on the review`() {
        // Given
        val expected = Sheet.Section.Review

        // When
        val actual = theSheetAfter(readyHero(WIZARD)).at

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hero built from nothing starts as the ready fighter, looking at the species first`() {
        // Given
        val expected = theSheetAfter(readyHero(FIGHTER)).lookingAt(Sheet.Section.Species)

        // When
        val actual = theSheetAfter(BUILD_YOURSELF)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `completing a ready hero's sheet again changes nothing`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE))

        // When
        val actual = THE_RULEBOOK_WITH_COMPANIONS.completed(expected.draft(), expected.method, expected.at)

        // Then
        assertEquals(expected, actual)
    }
}
