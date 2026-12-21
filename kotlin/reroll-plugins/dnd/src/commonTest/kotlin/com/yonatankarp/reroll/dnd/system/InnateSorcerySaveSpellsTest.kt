package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.sorcererKnowingSleep
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.testSpellId
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An unleashed sorcerer's spells saved against, at its spell save DC raised from 10 to 11. Sleep, a sorcerer spell here,
// aimed at a goblin on 5,1 beside another on 6,1, 40 feet off: a goblin rolling 11 for a 10 on its Wisdom save stays
// awake against 10 and falls asleep against 11, saving again against 11. Sorcerous Flame, made up for these tests,
// is Sacred Flame on the Sorcerer's list (a Dexterity save or 1d8 Radiant, 60 feet): no shipped sorcerer spell saved
// against deals damage to one foe, and the judge weighs such a spell with its raised DC.

private val SORCEROUS_FLAME = Spell(
    testSpellId("sorcerous-flame"), Spell.Level.of(0), 60,
    Spell.Resolution.Save(
        Ability.Dexterity,
        Spell.Resolution.Save.OnFail.Damages(DiceExpression.of("1d8"), DamageType.Radiant, DiceExpression.of("1d8")),
    ),
)

private val SORCERER_KNOWING_SLEEP = pregen("sorcerer-sleep", "Human Sorcerer", sorcererKnowingSleep().built(), "dagger")

private val SORCERER_KNOWING_THE_FLAME =
    pregen("sorcerer-flame", "Human Sorcerer", sorcererKnowingSleep(SORCEROUS_FLAME).built(), "dagger")

private val SLEEP_AIMED = TurnChoice.Cast(SLEEP.id, TurnChoice.Cast.Aim.Area)

private val THE_FLAME_AT_THE_GOBLIN =
    TurnChoice.Cast(SORCEROUS_FLAME.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)))

private fun calmSorcerer(): Actor = aSorcerer(pregen = SORCERER_KNOWING_SLEEP)

private fun unleashedSorcerer(round: Int = 11): Actor = aSorcerer(*unleashed(round).toTypedArray(), pregen = SORCERER_KNOWING_SLEEP)

private fun DndState.sleepAimedAtTheGoblins(vararg faces: Int) = played(sleepAimedAt(Square(5, 1)), *faces).events

class InnateSorcerySaveSpellsTest {
    @Test
    fun `a goblin rolling a 10 stays awake against a calm sorcerer's sleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(calmSorcerer())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 10, 11, 10)) +
            Occurrence.Own(aSave(GOBLIN_2, Ability.Wisdom, 10, 15, 14))

        // When
        val actual = fight.sleepAimedAtTheGoblins(11, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin rolling a 10 falls asleep against an unleashed sorcerer's sleep and saves again against 11`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(unleashedSorcerer())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 11, 11, 10)) +
            Occurrence.Own(DndEvent.EffectAdded(GOBLIN, putToSleep(dc = 11))) + Occurrence.Own(aSave(GOBLIN_2, Ability.Wisdom, 11, 15, 14))

        // When
        val actual = fight.sleepAimedAtTheGoblins(11, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin rolling an 11 stays awake against an unleashed sorcerer's sleep`() {
        // Given
        val fight = theWizardFacingTheSleepyGoblins(unleashedSorcerer())
        val expected = SLEEP_PAID + CONCENTRATING_ON_SLEEP + Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 11, 12, 11)) +
            Occurrence.Own(aSave(GOBLIN_2, Ability.Wisdom, 11, 15, 14))

        // When
        val actual = fight.sleepAimedAtTheGoblins(12, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm sorcerer weighs its sleep at the goblins with its plain dc`() {
        // Given
        val expected = 1.7145253125000002

        // When
        val actual = theWizardFacingTheSleepyGoblins(calmSorcerer()).worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer weighs its sleep at the goblins with its raised dc`() {
        // Given
        val expected = 1.89189

        // When
        val actual = theWizardFacingTheSleepyGoblins(unleashedSorcerer()).worthOfTheTurns(SLEEP_AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a calm sorcerer weighs a flame the goblin saves against with its plain dc`() {
        // Given
        val expected = 0.591215625

        // When
        val actual = aGoblinOffFromTheSorcerer(aSorcerer(pregen = SORCERER_KNOWING_THE_FLAME)).inRound(3)
            .worthOfTheTurns(THE_FLAME_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unleashed sorcerer weighs a flame the goblin saves against with its raised dc`() {
        // Given
        val unleashedWithTheFlame = aSorcerer(*unleashed(13).toTypedArray(), pregen = SORCERER_KNOWING_THE_FLAME)
        val expected = 0.675675

        // When
        val actual = aGoblinOffFromTheSorcerer(unleashedWithTheFlame).inRound(3).worthOfTheTurns(THE_FLAME_AT_THE_GOBLIN)

        // Then
        assertEquals(expected, actual)
    }
}
