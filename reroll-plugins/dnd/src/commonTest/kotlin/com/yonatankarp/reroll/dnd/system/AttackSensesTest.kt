package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attacks by and at creatures with Blindsight or Truesight, which see past Blinded and Invisible as far as they reach.
// The ground of the dark arena, lit where these stand unless a test says otherwise. The fighter has Armor Class 19 and
// a longsword at +5 (shortbow +3); goblins have Armor Class 15 and a Scimitar at +4.

private val PLAYER = ActorId.PLAYER

class AttackSensesTest {
    @Test
    fun `the fighter swings at a blinded goblin with blindsight beside it with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT)), listOf(15, 4).take(1))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin with blindsight slashes at the fighter beside it with no disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15, 4).take(1))

        // When
        val actual = fight.attackRolled(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter swings with advantage at a blinded goblin warrior beside it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))) to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter swings at a blindsight goblin beside it with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS)), listOf(4, 15).take(1))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blindsight goblin slashes at the invisible fighter beside it with no disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT)), listOf(15, 4).take(1))

        // When
        val actual = fight.attackRolled(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter shoots a truesight goblin 30 feet off with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aTruesightGoblin() to Square(5, 11))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 4, 7, GOBLIN, 15, A_MISS)), listOf(4, 15).take(1))

        // When
        val actual = fight.attackRolled(PLAYER, SHORTBOW, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the invisible fighter shoots with advantage at a truesight goblin 35 feet off`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aTruesightGoblin() to Square(5, 12))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, SHORTBOW, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter shoots with disadvantage at an invisible goblin in the darkness, even the two together`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = listOf(given(Condition.Invisible, by = GOBLIN))) to Square(5, 15))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 4, 7, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 4).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, SHORTBOW, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }
}
