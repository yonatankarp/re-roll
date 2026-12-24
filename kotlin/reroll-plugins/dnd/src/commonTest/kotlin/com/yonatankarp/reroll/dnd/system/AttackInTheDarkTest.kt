package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Attacks in the dark: attacking a creature on a square too dark to see has Disadvantage, and one that can't see its
// attacker's square gives Advantage. Bright Light, but Dim Light down column 10 (rows 0 to 14) and Darkness on every
// row from 15 down. The fighter has Armor Class 19 and a longsword at +5 (shortbow +3); goblins have Armor Class 15 and
// a Scimitar at +4.

private val PLAYER = ActorId.PLAYER

class AttackInTheDarkTest {
    @Test
    fun `the fighter in the light swings with disadvantage at a goblin in the darkness beside it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 14), aGoblin() to Square(5, 15))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 4).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness swings with advantage at a goblin in the light, which can't see it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 15), aGoblin() to Square(5, 14))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter and a goblin both in the darkness cancel out to one d20`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aGoblin() to Square(5, 15))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT)), listOf(15, 4).take(1))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter and a goblin in dim light see each other well enough`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(10, 5), aGoblin() to Square(10, 4))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 15, 20, GOBLIN, 15, A_HIT)), listOf(15, 4).take(1))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter swings with disadvantage at a darkvision goblin in the darkness, which sees it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aDarkvisionGoblin() to Square(5, 15))
        val expected = Attacked(listOf(reported(PLAYER, LONGSWORD, 4, 9, GOBLIN, 15, A_MISS, setAside = 15)), listOf(15, 4).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, LONGSWORD, GOBLIN, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a darkvision goblin in the darkness slashes with advantage at the fighter, who can't see it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aDarkvisionGoblin() to Square(5, 15))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 15, 19, PLAYER, 19, A_HIT, setAside = 4)), listOf(4, 15).take(2))

        // When
        val actual = fight.attackRolled(GOBLIN, SCIMITAR, PLAYER, 4, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior slashes with disadvantage at the fighter in the darkness beside it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 15), aGoblin() to Square(5, 14))
        val expected = Attacked(listOf(reported(GOBLIN, SCIMITAR, 4, 8, PLAYER, 19, A_MISS, setAside = 15)), listOf(15, 4).take(2))

        // When
        val actual = fight.attackRolled(GOBLIN, SCIMITAR, PLAYER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness shoots with advantage at a goblin in the light 55 feet off`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 25), aGoblin() to Square(5, 14))
        val expected = Attacked(listOf(reported(PLAYER, SHORTBOW, 15, 18, GOBLIN, 15, A_HIT, setAside = 4)), listOf(4, 15).take(2))

        // When
        val actual = fight.attackRolled(PLAYER, SHORTBOW, GOBLIN, 4, 15)

        // Then
        assertEquals(expected, actual)
    }
}
