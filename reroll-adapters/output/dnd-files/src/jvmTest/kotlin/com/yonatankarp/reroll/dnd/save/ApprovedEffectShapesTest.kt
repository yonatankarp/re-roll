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
// written only where it is so, as an effect from before it reads as it was; what hampers a creature's turns,
// and an outline.

private const val THE_EVENT = "save.log.0.events.1"

private val DRAINED = ActiveEffect(
    ActiveEffect.Source.ofPrinted(0), THE_GOBLIN, ActiveEffect.What.Changes(Modifier.MaxHpBonus(-6)), ActiveEffect.Lasts.UntilEnded,
    lingers = ActiveEffect.Lingers.UntilALongRest,
)

private val CHARMED = ActiveEffect(
    ActiveEffect.Source.of("spell:srd52:spell/charm-person"), THE_ROGUE, ActiveEffect.What.Has(Condition.Charmed),
    ActiveEffect.Lasts.UntilEnded, endsOnCasterSideDamage = true,
)

/**
 * Each shape of an effect #238 approved, one of each, told apart from the golden save ([EVERY_KIND]), which stays as it
 * was committed: the drain, the charm, then each modifier.
 */
val EVERY_APPROVED_EFFECT: List<ActiveEffect> = listOf(DRAINED, CHARMED) +
    listOf(Modifier.NoReactions, Modifier.OneActionOrBonusAction, Modifier.HalfSpeed, Modifier.Outlined).map {
        ActiveEffect(ActiveEffect.Source.ofPrinted(1), THE_GOBLIN, ActiveEffect.What.Changes(it), ActiveEffect.Lasts.UntilEnded)
    }

/** The charm as a save writes it, with [end] after its shake, which any damage ends where [endsOnDamage] says. */
private fun theCharmWritten(end: String, endsOnDamage: Boolean = false) =
    """{"kind":"dnd5.5e:effectAdded","actor":"goblin","effect":{"source":"spell:srd52:spell/charm-person","caster":"rogue",""" +
        """"what":{"is":"has","condition":"Charmed"},"lasts":"UntilEnded","endsOnDamage":$endsOnDamage,"shaken":false$end}}"""

class ApprovedEffectShapesTest {
    @Test
    fun `each effect of an approved shape reads back as saved`() {
        // Given
        val save = aSaveHolding(events = EVERY_APPROVED_EFFECT.map { DndEvent.EffectAdded(THE_GOBLIN, it) })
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
    fun `each modifier is written as a tag with no fields`() {
        // Given
        val expected = listOf("noReactions", "oneActionOrBonusAction", "halfSpeed", "outlined").map { tagged("changes", "modifier" to tagged(it)) }

        // When
        val actual = EVERY_APPROVED_EFFECT.drop(2).map { it.stored.fields["what"] }

        // Then
        assertEquals(expected, actual)
    }
}
