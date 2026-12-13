package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.DIVINE_FAVOR
import com.yonatankarp.reroll.dnd.spellcasting.HEX
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What the party's judge weighs Hex and Divine Favor worth, and what a fresh companion casts. The warlock companion on
// 5,5 beside a goblin warrior on 5,4 with another on 9,5; the paladin companion on 5,5 beside one on 5,4; no one else in
// the fight but the player, far off on 20,20, when the turn is asked. Hex is worth its curse on the warlock's hits and a tenth of the goblin's round for the one ability the
// warlock would pick, less the slot; Divine Favor a fifth of the paladin's own round, less the slot, and nothing once
// it holds.

private fun theWarlockBesideTwoGoblins() = anArena(aHexingWarlock() to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5))

private fun thePaladinBesideAGoblin(paladin: Actor = aFavoredPaladin()) = anArena(paladin to Square(5, 5), aGoblin() to Square(5, 4))

private val HEX_AT_THE_GOBLIN = TurnChoice.Cast(HEX.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))

private val FAVOR = TurnChoice.Cast(DIVINE_FAVOR.id, TurnChoice.Cast.Aim.At(ALLY, TurnChoice.Use.Looks.HitPoints(12)))

class HexPolicyTest {
    @Test
    fun `hex at the goblin beside the fresh warlock weighs its curse and the strength it would hinder, less the slot`() {
        // Given
        val expected = 3.2356388728125003

        // When
        val actual = theWarlockBesideTwoGoblins().worthUnderHex(HEX_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fresh warlock curses the first goblin`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/hex|goblin")

        // When
        val actual = theCompanionAmong(aHexingWarlock(), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 5)).answerUnderHex()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine favor weighs a fifth of the paladin's round, less the slot`() {
        // Given
        val expected = 0.4729216406250001

        // When
        val actual = thePaladinBesideAGoblin().worthUnderHex(FAVOR)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `divine favor already holding the paladin weighs nothing`() {
        // Given
        val expected = 0.0

        // When
        val actual = thePaladinBesideAGoblin(aFavoredPaladin(listOf(FAVORED))).worthUnderHex(FAVOR)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the favored paladin's battleaxe weighs its favor's die besides`() {
        // Given
        val swing = TurnChoice.Use(KnownAction.Id.Wielded(srdItem("battleaxe")), GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))
        val expected = 0.9550406250000002

        // When
        val actual = thePaladinBesideAGoblin(aFavoredPaladin(listOf(FAVORED), Actor.Spent(mapOf(Actor.Resource.SpellSlot(1) to 1)))).worthUnderHex(swing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fresh paladin calls divine favor first`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/divine-favor|ally")

        // When
        val actual = theCompanionAmong(aFavoredPaladin(), aGoblin() to Square(5, 4)).answerUnderHex()

        // Then
        assertEquals(expected, actual)
    }
}
