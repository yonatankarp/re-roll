package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability.Charisma
import com.yonatankarp.reroll.dnd.ability.Ability.Constitution
import com.yonatankarp.reroll.dnd.ability.Ability.Intelligence
import com.yonatankarp.reroll.dnd.ability.Ability.Wisdom
import com.yonatankarp.reroll.dnd.ability.ScoreMethod
import com.yonatankarp.reroll.dnd.character.ACOLYTE
import com.yonatankarp.reroll.dnd.character.CRIMINAL
import com.yonatankarp.reroll.dnd.character.ELF
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import com.yonatankarp.reroll.dnd.character.WIZARD
import kotlin.test.Test
import kotlin.test.assertEquals

// Changing the sheet's species, background, scores, increase and picks, and walking its parts.
class SheetChangesTest {
    @Test
    fun `next walks from the species through the name to the review`() {
        // Given
        val walked = listOf(BUILD_YOURSELF) + List(6) { "next" }
        val expected = listOf(
            Sheet.Section.Species, Sheet.Section.Class, Sheet.Section.Background, Sheet.Section.Abilities,
            Sheet.Section.Skills, Sheet.Section.Name, Sheet.Section.Review,
        )

        // When
        val actual = walked.indices.map { theSheetAfter(*walked.take(it + 1).toTypedArray()).at }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going to a part changes only what the player looks at`() {
        // Given
        val expected = theSheetAfter(readyHero(ROGUE)).lookingAt(Sheet.Section.Abilities)

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "at:abilities")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going to a part keeps what each choice offers`() {
        // Given
        val elves = DndSystem(aRulebookWithCompanions(species = listOf(ELF), backgrounds = listOf(A_SKILLED_ACOLYTE)))
        val expected = theSheetAfter(readyHero(ROGUE), rules = elves).let { it.offers to it.originOffers }

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "at:abilities", rules = elves).let { it.offers to it.originOffers }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another species keeps the class's picks`() {
        // Given
        val rogue = theSheetAfter(readyHero(ROGUE)).hero
        val expected = rogue.copy(species = ORC)

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "species:${ORC.id}").hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another background takes the class's increase for it, and a skill it gives is picked again`() {
        // Given
        val rogue = theSheetAfter(readyHero(ROGUE)).hero
        val expected = rogue.copy(
            background = ACOLYTE,
            increase = mapOf(Wisdom to 2, Charisma to 1),
            picks = rogue.picks + ("skills" to listOf("acrobatics", "perception", "persuasion", "stealth")),
        )

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "background:${ACOLYTE.id}").hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another of the background's increases is kept`() {
        // Given
        val expected = mapOf(Intelligence to 2, Constitution to 1)

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "increase:int:2,con:1").increase

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `swapping two standard scores keeps the rest`() {
        // Given
        val expected = scoresOf("15/8/14/10/13/12")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "scores:str=15,dex=8,con=14,int=10,wis=13,cha=12").base

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `buying the scores with points starts from the standard array, which costs the whole budget`() {
        // Given
        val fighter = theSheetAfter(readyHero(FIGHTER)).hero
        val expected = fighter.copy(method = ScoreMethod.PointBuy)

        // When
        val actual = theSheetAfter(readyHero(FIGHTER), "method:pointBuy").hero

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `going back to the standard array drops the scores bought for the class's own`() {
        // Given
        val expected = theSheetAfter(readyHero(FIGHTER))

        // When
        val actual = theSheetAfter(
            readyHero(FIGHTER), "method:pointBuy", "scores:str=14,dex=14,con=13,int=8,wis=12,cha=10", "method:standard",
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill picked drops the oldest skill taken and comes after the rest`() {
        // Given
        val expected = listOf("perception", "insight", "persuasion", "athletics")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "pick:skills=perception|insight|persuasion|athletics").hero.picks["skills"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill made an expertise drops the oldest expertise and keeps the other`() {
        // Given
        val expected = listOf("acrobatics", "insight")

        // When
        val actual = theSheetAfter(readyHero(ROGUE), "pick:expertise=acrobatics|insight").hero.picks["expertise"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pick changed keeps the picks changed before it`() {
        // Given
        val expected = mapOf(
            "skills" to listOf("perception", "insight", "persuasion", "athletics"),
            "expertise" to listOf("sleightOfHand", "insight"),
            "weapon-mastery" to listOf("srd52:item/rapier", "srd52:item/light-crossbow"),
        )

        // When
        val actual = theSheetAfter(
            readyHero(ROGUE), "pick:skills=perception|insight|persuasion|athletics",
            "pick:expertise=sleightOfHand|insight",
        ).hero.picks

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every change but going to a part keeps the part the player looks at`() {
        // Given
        val changes = listOf(
            "species:${ORC.id}", "class:${WIZARD.id}", "background:${CRIMINAL.id}", "method:pointBuy",
            "scores:str=14,dex=15,con=13,int=8,wis=12,cha=10", "increase:dex:2,str:1", "pick:skills=perception|history",
        )
        val expected = changes.map { Sheet.Section.Species }

        // When
        val actual = changes.map { theSheetAfter(BUILD_YOURSELF, it).at }

        // Then
        assertEquals(expected, actual)
    }
}
