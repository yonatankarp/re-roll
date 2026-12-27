package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// Hiding in the dark: a foe that doesn't see the hider's square at all is one it may hide from, as is one Blinded to it
// beyond its Blindsight. Bright Light, but Dim Light down column 10 (rows 0 to 14) and Darkness on every row from 15
// down. The fighter's turn, its action free.

class HideInTheDarkTest {
    @Test
    fun `the fighter in the darkness may hide from a goblin warrior in the light`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 20), aGoblin() to Square(5, 5))
        val expected = true

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the light may not hide from a goblin warrior in the darkness`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin() to Square(5, 20))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in dim light may not hide from a goblin warrior`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(10, 5), aGoblin() to Square(5, 5))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness may not hide from a darkvision goblin 30 feet off`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 20), aDarkvisionGoblin() to Square(5, 14))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness may hide from a darkvision goblin 65 feet off`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 27), aDarkvisionGoblin() to Square(5, 14))
        val expected = true

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may not hide from a blinded goblin with blindsight beside it`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter may hide from a blinded goblin with blindsight 20 feet off`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 9))
        val expected = true

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness may not hide while the first of three goblins has darkvision`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 20), aDarkvisionGoblin() to Square(5, 14), aGoblin(GOBLIN_2) to Square(6, 5), aGoblin(GOBLIN_3) to Square(7, 5))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness may not hide while the second of three goblins has darkvision`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 20), aGoblin() to Square(6, 5), aDarkvisionGoblin(GOBLIN_2) to Square(5, 14), aGoblin(GOBLIN_3) to Square(7, 5))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness may not hide while the last of three goblins has darkvision`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 20), aGoblin() to Square(5, 5), aGoblin(GOBLIN_2) to Square(6, 5), aDarkvisionGoblin(GOBLIN_3) to Square(5, 14))
        val expected = false

        // When
        val actual = fight.offersToHide()

        // Then
        assertEquals(expected, actual)
    }
}
