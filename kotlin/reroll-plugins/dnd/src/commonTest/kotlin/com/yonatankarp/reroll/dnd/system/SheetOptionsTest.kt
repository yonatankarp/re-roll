package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.ROGUE
import kotlin.test.Test
import kotlin.test.assertEquals

// What the sheet offers the player: each change the rules allow from where the sheet stands, and nothing else.
class SheetOptionsTest {
    private val readyRogue = theSheetOptionsAfter(readyHero(ROGUE))

    private val fighterBuyingScores = arrayOf(readyHero(FIGHTER), "method:pointBuy")

    @Test
    fun `the review offers beginning the adventure first, and going to each other part`() {
        // Given
        val expected = listOf("accept", "at:species", "at:class", "at:background", "at:abilities", "at:skills", "at:name")

        // When
        val actual = readyRogue.take(7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before the review the sheet offers the next part first, and beginning the adventure at once`() {
        // Given
        val expected = listOf("next", "accept", "at:class", "at:background")

        // When
        val actual = theSheetOptionsAfter(BUILD_YOURSELF).take(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each other species, class and background is offered in the content's order, then the other method`() {
        // Given
        val expected = listOf(
            "species:srd52:species/orc",
            "class:srd52:class/cleric", "class:srd52:class/fighter", "class:srd52:class/wizard",
            "background:srd52:background/acolyte", "background:srd52:background/sage",
            "background:srd52:background/soldier",
            "method:pointBuy",
        )

        // When
        val actual = readyRogue.drop(7).take(8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the standard array offers swapping each pair of abilities, in order`() {
        // Given
        val expected = listOf(
            "scores:str=15,dex=8,con=14,int=10,wis=13,cha=12", "scores:str=14,dex=15,con=8,int=10,wis=13,cha=12",
            "scores:str=10,dex=15,con=14,int=8,wis=13,cha=12", "scores:str=13,dex=15,con=14,int=10,wis=8,cha=12",
            "scores:str=12,dex=15,con=14,int=10,wis=13,cha=8", "scores:str=8,dex=14,con=15,int=10,wis=13,cha=12",
            "scores:str=8,dex=10,con=14,int=15,wis=13,cha=12", "scores:str=8,dex=13,con=14,int=10,wis=15,cha=12",
            "scores:str=8,dex=12,con=14,int=10,wis=13,cha=15", "scores:str=8,dex=15,con=10,int=14,wis=13,cha=12",
            "scores:str=8,dex=15,con=13,int=10,wis=14,cha=12", "scores:str=8,dex=15,con=12,int=10,wis=13,cha=14",
            "scores:str=8,dex=15,con=14,int=13,wis=10,cha=12", "scores:str=8,dex=15,con=14,int=12,wis=13,cha=10",
            "scores:str=8,dex=15,con=14,int=10,wis=12,cha=13",
        )

        // When
        val actual = readyRogue.filter { it.startsWith("scores:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the whole budget spent, points offer only lowering a score, and none below 8`() {
        // Given
        val expected = listOf(
            "scores:str=14,dex=14,con=13,int=8,wis=12,cha=10", "scores:str=15,dex=13,con=13,int=8,wis=12,cha=10",
            "scores:str=15,dex=14,con=12,int=8,wis=12,cha=10", "scores:str=15,dex=14,con=13,int=8,wis=11,cha=10",
            "scores:str=15,dex=14,con=13,int=8,wis=12,cha=9",
        )

        // When
        val actual = theSheetOptionsAfter(*fighterBuyingScores).filter { it.startsWith("scores:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with points to spare, each score may go up as far as 15 or down to 8`() {
        // Given
        val expected = listOf(
            "scores:str=15,dex=14,con=13,int=8,wis=12,cha=10", "scores:str=13,dex=14,con=13,int=8,wis=12,cha=10",
            "scores:str=14,dex=15,con=13,int=8,wis=12,cha=10", "scores:str=14,dex=13,con=13,int=8,wis=12,cha=10",
            "scores:str=14,dex=14,con=14,int=8,wis=12,cha=10", "scores:str=14,dex=14,con=12,int=8,wis=12,cha=10",
            "scores:str=14,dex=14,con=13,int=9,wis=12,cha=10", "scores:str=14,dex=14,con=13,int=8,wis=13,cha=10",
            "scores:str=14,dex=14,con=13,int=8,wis=11,cha=10", "scores:str=14,dex=14,con=13,int=8,wis=12,cha=11",
            "scores:str=14,dex=14,con=13,int=8,wis=12,cha=9",
        )

        // When
        val actual = theSheetOptionsAfter(*fighterBuyingScores, "scores:str=14,dex=14,con=13,int=8,wis=12,cha=10")
            .filter { it.startsWith("scores:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the background's other increases are offered, each +2 and +1 pair then +1 to all three`() {
        // Given
        val expected = listOf(
            "increase:dex:2,int:1", "increase:con:2,dex:1", "increase:con:2,int:1", "increase:int:2,dex:1",
            "increase:int:2,con:1", "increase:dex:1,con:1,int:1",
        )

        // When
        val actual = readyRogue.filter { it.startsWith("increase:") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill the class offers that isn't taken may be picked, the oldest skill taken giving way`() {
        // Given
        val expected = listOf(
            "pick:skills=perception|insight|persuasion|athletics", "pick:skills=perception|insight|persuasion|deception",
            "pick:skills=perception|insight|persuasion|intimidation",
            "pick:skills=perception|insight|persuasion|investigation",
        )

        // When
        val actual = readyRogue.filter { it.startsWith("pick:skills=") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an expertise may be taken in any other skill the hero is proficient in, the oldest expertise giving way`() {
        // Given
        val expected = listOf(
            "pick:expertise=acrobatics|insight", "pick:expertise=acrobatics|perception",
            "pick:expertise=acrobatics|persuasion", "pick:expertise=acrobatics|sleightOfHand",
        )

        // When
        val actual = readyRogue.filter { it.startsWith("pick:expertise=") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's other fighting style is offered in place of Defense`() {
        // Given
        val expected = listOf("pick:fighting-style=srd52:feat/two-weapon-fighting")

        // When
        val actual = theSheetOptionsAfter(readyHero(FIGHTER)).filter { it.startsWith("pick:fighting-style=") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing else is offered after the picks`() {
        // Given
        val expected = "pick:weapon-mastery=srd52:item/light-crossbow|srd52:item/whip"

        // When
        val actual = readyRogue.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready rogue's review offers 61 options in all`() {
        // Given
        val expected = 61

        // When
        val actual = readyRogue.size

        // Then
        assertEquals(expected, actual)
    }
}
