package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals

// The shapes #238 approved for an effect's end: one only a Long Rest ends, and one only its caster's side's damage ends,
// written only where it is so, as an effect from before it reads as it was; and what hampers a creature's turns.

private const val THE_EVENT = "save.log.0.events.1"

private val DRAINED = ActiveEffect(
    ActiveEffect.Source.ofPrinted(0), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.MaxHpBonus(-6)), ActiveEffect.Lasts.UntilEnded,
    lingers = ActiveEffect.Lingers.UntilALongRest,
)

private val CHARMED = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/charm-person"), THE_ROGUE, ActiveEffect.What.Has(Condition.Charmed),
    ActiveEffect.Lasts.UntilEnded, endsOnCasterSideDamage = true,
)

/** The charm as a save writes it, with [end] after its shake, which any damage ends where [endsOnDamage] says. */
private fun theCharmWritten(end: String, endsOnDamage: Boolean = false) =
    """{"kind":"dnd5.5e:effectAdded","actor":"goblin","effect":{"source":"spell:srd52:spell/charm-person","caster":"rogue",""" +
        """"what":{"is":"has","condition":"Charmed"},"lasts":"UntilEnded","endsOnDamage":$endsOnDamage,"shaken":false$end}}"""

class ApprovedEffectShapesTest {
    @Test
    fun `a drain until a long rest and a charm its caster's side ends read back as saved`() {
        // Given
        val save = aSaveHolding(events = listOf(DRAINED, CHARMED).map { DndEvent.EffectAdded(THE_GOBLIN, it) })
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each end is written as approved, and the side's damage only where it ends the effect`() {
        // Given
        val expected = listOf(tagged("untilALongRest"), null, null, true.stored)

        // When
        val actual = listOf(DRAINED, CHARMED).flatMap { effect ->
            listOf(effect.stored.fields["lingers"], effect.stored.fields["endsOnCasterSideDamage"])
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an effect ended both by any damage and by its caster's side's alone is malformed`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.effect"))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith(theCharmWritten(""","endsOnCasterSideDamage":true""", endsOnDamage = true)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an outline is written as a tag and reads back as saved`() {
        // Given
        val outlined = CHARMED.copy(what = ActiveEffect.What.Changes(Modifier.Outlined))
        val save = aSaveHolding(events = listOf(DndEvent.EffectAdded(THE_GOBLIN, outlined)))
        val expected = tagged("changes", "modifier" to tagged("outlined")) to SaveFormat.Read.Saved(save)

        // When
        val actual = outlined.stored.fields["what"] to storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what hampers a creature's turns is written as a tag each and reads back as saved`() {
        // Given
        val hampers = listOf(Modifier.NoReactions, Modifier.OneActionOrBonusAction, Modifier.HalfSpeed)
        val save = aSaveHolding(events = hampers.map { DndEvent.EffectAdded(THE_GOBLIN, CHARMED.copy(what = ActiveEffect.What.Changes(it))) })
        val expected = listOf("noReactions", "oneActionOrBonusAction", "halfSpeed").map { tagged("changes", "modifier" to tagged(it)) } to
            SaveFormat.Read.Saved(save)

        // When
        val written = hampers.map { CHARMED.copy(what = ActiveEffect.What.Changes(it)).stored.fields["what"] }
        val actual = written to storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }
}
