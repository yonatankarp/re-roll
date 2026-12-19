package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.FIRE_BOLT
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// How a sensible sorcerer weighs Innate Sorcery: Advantage on its spell attacks is worth a quarter of its own round, the
// higher DC nothing, less the use it spends; nothing while it holds it already. Unleashed, its spell attacks are weighed
// with their Advantage. A fresh turn casts Magic Missile with its slot first; with its action spent, it unleashes. The
// sorcerer 20 feet from a goblin.

private val UNHURT = TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)

private val FIRE_BOLT_AT_THE_GOBLIN = TurnChoice.Use(KnownAction.Id.Cast(FIRE_BOLT.id), GOBLIN, UNHURT)

class InnateSorceryPolicyTest {
    @Test
    fun `innate sorcery is worth a quarter of the sorcerer's round less the use it spends`() {
        // Given
        val expected = 2.3293921875

        // When
        val actual = aGoblinOffFromTheSorcerer().worthOfTheTurns(UNLEASHING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `innate sorcery is worth nothing to a sorcerer that holds it`() {
        // Given
        val expected = 0.0

        // When
        val actual = aGoblinOffFromTheSorcerer(aSorcerer(*unleashed(13).toTypedArray())).inRound(3).worthOfTheTurns(UNLEASHING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm sorcerer's fire bolt is weighed with one d20`() {
        // Given
        val expected = 0.86711625

        // When
        val actual = aGoblinOffFromTheSorcerer().inRound(3).worthOfTheTurns(FIRE_BOLT_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer's fire bolt is weighed with its advantage`() {
        // Given
        val expected = 1.3873860000000002

        // When
        val actual = aGoblinOffFromTheSorcerer(aSorcerer(*unleashed(13).toTypedArray())).inRound(3).worthOfTheTurns(FIRE_BOLT_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fresh sorcerer casts magic missile with its slot first`() {
        // Given
        val expected = Option.Id("spell:srd52:spell/magic-missile|goblin")

        // When
        val actual = aGoblinOffFromTheSorcerer().partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sorcerer with its action spent unleashes innate sorcery`() {
        // Given
        val expected = INNATE_SORCERY_OPTION.id

        // When
        val actual = aGoblinOffFromTheSorcerer(aSorcerer(budget = ACTION_SPENT)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
