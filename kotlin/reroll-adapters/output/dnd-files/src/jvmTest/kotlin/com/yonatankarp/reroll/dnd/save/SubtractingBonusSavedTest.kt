package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.RollBonus
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.save.record.Stored
import kotlin.test.Test
import kotlin.test.assertEquals

// Dice a modifier takes off a creature's rolls, as Bane's: a save keeps that they subtract, and dice that add are
// written as they always were, with no word of subtracting, so a save from before Bane reads as it was saved.

private fun anEffectAdding(bonus: RollBonus) = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/bane"), THE_ROGUE, ActiveEffect.What.Changes(Modifier.Adds(bonus)),
    ActiveEffect.Lasts.WhileConcentrating,
)

private val A_D4_OFF_ATTACKS = RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"), subtracts = true)

private val A_D4_ON_ATTACKS = RollBonus(RollBonus.Roll.AttackRolls, DiceExpression.of("1d4"))

private const val THE_EVENT = "save.log.0.events.1"

/** Bane's d4 off the goblin's attack rolls, as a save holds it, its subtracting written as [subtracts]. */
private fun baneWrittenWith(subtracts: String) =
    """{"kind":"dnd5.5e:effectAdded","actor":"player","effect":{"source":"spell:srd52:spell/bane","caster":"player",""" +
        """"what":{"is":"changes","modifier":{"is":"adds","to":"AttackRolls","dice":"1d4","subtracts":$subtracts}},""" +
        """"lasts":"WhileConcentrating","endsOnDamage":false,"shaken":false}}"""

class SubtractingBonusSavedTest {
    @Test
    fun `a goblin's d4 off its attack rolls reads back taken off`() {
        // Given
        val save = aSaveHolding(events = listOf(DndEvent.EffectAdded(THE_GOBLIN, anEffectAdding(A_D4_OFF_ATTACKS))))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice taken off are written as subtracting`() {
        // Given
        val expected = Stored.Truth(true)

        // When
        val actual = (anEffectAdding(A_D4_OFF_ATTACKS).stored.fields["what"] as? Stored.Record)
            ?.fields?.get("modifier")?.let { it as? Stored.Record }?.fields?.get("subtracts")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `dice added are written with no word of subtracting`() {
        // Given
        val expected = setOf("is", "to", "dice")

        // When
        val actual = (anEffectAdding(A_D4_ON_ATTACKS).stored.fields["what"] as? Stored.Record)
            ?.fields?.get("modifier")?.let { it as? Stored.Record }?.fields?.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's d4 on its attack rolls reads back added`() {
        // Given
        val save = aSaveHolding(events = listOf(DndEvent.EffectAdded(THE_GOBLIN, anEffectAdding(A_D4_ON_ATTACKS))))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `subtracting written as words is malformed where it stands`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.effect.what.modifier.subtracts"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(baneWrittenWith("\"yes\"")))

        // Then
        assertEquals(expected, actual)
    }
}
