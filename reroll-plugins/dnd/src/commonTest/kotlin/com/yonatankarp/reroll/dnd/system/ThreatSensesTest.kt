package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How Blindsight and Truesight edge the fighter's likely damage, as the judge of a fight weighs it: they see past
// Blinded and Invisible as far as they reach. Light is left out of the judge. The fighter (longsword +5, 1d8+3)
// against a goblin with Armor Class 15, and the goblin (Scimitar +4, 1d6+2) against the fighter's Armor Class 19.

private val PLAYER = ActorId.PLAYER
private const val UNHAMPERED = 5.089218750000001
private const val WITH_ADVANTAGE = 7.3793671875000015
private const val SLASHED = 1.7325000000000002
private const val SLASHED_WITH_DISADVANTAGE = 0.51975

class ThreatSensesTest {
    @Test
    fun `an invisible fighter is likely to swing at a blindsight goblin beside it with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4))
        val expected = UNHAMPERED

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is likely to swing at a goblin warrior beside it with advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter is likely to swing at a blinded goblin with blindsight beside it with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = UNHAMPERED

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter is likely to swing at a blinded goblin warrior beside it with advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))) to Square(5, 4))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter in the darkness is likely to swing at a goblin in the darkness as in the light`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 16), aGoblin() to Square(5, 15))
        val expected = UNHAMPERED

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is likely to swing at a truesight goblin 30 feet off with no advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aTruesightGoblin() to Square(5, 11))
        val expected = UNHAMPERED

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invisible fighter is likely to swing at a truesight goblin 35 feet off with advantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aTruesightGoblin() to Square(5, 12))
        val expected = WITH_ADVANTAGE

        // When
        val actual = fight.likelyDamageOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin with blindsight is likely to slash at the fighter beside it with no disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aBlindsightGoblin(GOBLIN, Condition.Blinded) to Square(5, 4))
        val expected = SLASHED

        // When
        val actual = fight.likelyDamageOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin warrior is likely to slash at the fighter beside it with disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho() to Square(5, 5), aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER))) to Square(5, 4))
        val expected = SLASHED_WITH_DISADVANTAGE

        // When
        val actual = fight.likelyDamageOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blindsight goblin is likely to slash at the invisible fighter beside it with no disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aBlindsightGoblin() to Square(5, 4))
        val expected = SLASHED

        // When
        val actual = fight.likelyDamageOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin warrior is likely to slash at the invisible fighter beside it with disadvantage`() {
        // Given
        val fight = aDarkenedArena(theFighterWho(Condition.Invisible) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = SLASHED_WITH_DISADVANTAGE

        // When
        val actual = fight.likelyDamageOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
