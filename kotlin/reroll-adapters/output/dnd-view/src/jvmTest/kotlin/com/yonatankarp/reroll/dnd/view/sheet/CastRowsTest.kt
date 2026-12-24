package com.yonatankarp.reroll.dnd.view.sheet

import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.spellcasting.MAGE_ARMOR
import com.yonatankarp.reroll.dnd.system.ALLY
import com.yonatankarp.reroll.dnd.system.SRD_FIGHTER
import com.yonatankarp.reroll.dnd.system.SRD_WIZARD
import com.yonatankarp.reroll.dnd.system.aRunAs
import com.yonatankarp.reroll.dnd.system.player
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.aWizardBeside
import com.yonatankarp.reroll.dnd.view.aWizardKnowingTheRitualWithNoSlotLeft
import com.yonatankarp.reroll.dnd.view.hollisHurtWithAClericCompanion
import com.yonatankarp.reroll.dnd.view.hollisWithAClericCompanion
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting between fights from the player's sheet: a spell that does something then answers Cast, a ritual is cast
// from Rituals with no slot, and what the companions can cast now is on the player's sheet under Companions' help,
// since the player answers for the party between choices. A companion's own sheet answers nothing.

private const val CAST_HINT = "Cast between choices, outside a fight, on someone it helps"
private const val RITUAL_HINT = "Cast as a ritual, with no slot, where the party can rest"
private const val ALREADY_WARDED = "Already warded"

/** Mage Armor's ward on [target], cast by the player. */
private fun mageArmorOn(target: ActorId) = DndEvent.EffectAdded(
    target,
    ActiveEffect(
        ActiveEffect.Source.ofSpell(MAGE_ARMOR.id), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.ArmorClassBase(13)),
        ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(8),
    ),
)

/** The rows of [actor]'s sheet's section [title], in [state]. */
private fun rowsOf(state: DndState, title: String, actor: ActorId = ActorId.PLAYER): List<Sheet.Row> =
    THE_VIEW.party(state).first { it.actor == actor }.sections.first { it.title == title }.rows

/** Each row of [rows] by its label, with its answer. */
private fun answers(rows: List<Sheet.Row>) = rows.map { it.label to it.answer }

class CastRowsTest {
    @Test
    fun `the wizards mage armor answers cast and its fight spells answer nothing`() {
        // Given
        val expected = listOf(
            "Magic Missile (1)" to null,
            "Shield (1)" to null,
            "Sleep (1)" to null,
            "Mage Armor (1)" to Sheet.Answer(Option.Id("cast:player:srd52:spell/mage-armor"), "Cast", CAST_HINT),
        )

        // When
        val actual = answers(rowsOf(aRunAs(SRD_WIZARD), "Spells"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ritual the wizard knows is cast from rituals with no slot`() {
        // Given
        val ritual = Sheet.Answer(Option.Id("ritual:player:srd52:spell/warding-ritual"), "Cast as a ritual", RITUAL_HINT)
        val expected = listOf(Sheet.Row("srd52:spell/warding-ritual", "Ritual", answer = ritual))

        // When
        val actual = rowsOf(aWizardKnowingTheRitualWithNoSlotLeft(), "Rituals")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companions healing for the hurt player is on the players sheet`() {
        // Given
        val run = hollisHurtWithAClericCompanion()
        val expected = listOf(
            "Dara Wynn: Cure Wounds" to Sheet.Answer(Option.Id("cast:ally:srd52:spell/cure-wounds"), "Cast", CAST_HINT),
            "Dara Wynn: Healing Word" to Sheet.Answer(Option.Id("cast:ally:srd52:spell/healing-word"), "Cast", CAST_HINT),
        )

        // When
        val actual = answers(rowsOf(run, "Companions' help"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the companions own sheet answers none of its spells`() {
        // Given
        val run = hollisHurtWithAClericCompanion()
        val expected = listOf<Sheet.Answer?>(null, null, null, null)

        // When
        val actual = rowsOf(run, "Spells", ALLY).map { it.answer }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player unhurt the companions help is empty`() {
        // Given
        val expected = emptyList<Sheet.Row>()

        // When
        val actual = rowsOf(hollisWithAClericCompanion(), "Companions' help")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once mage armor wards the wizard its cast says it is already warded`() {
        // Given
        val ward = ActiveEffect(
            ActiveEffect.Source.ofSpell(MAGE_ARMOR.id), ActorId.PLAYER, ActiveEffect.What.Changes(Modifier.ArmorClassBase(13)),
            ActiveEffect.Lasts.UntilEnded, lingers = ActiveEffect.Lingers.Lasting(8),
        )
        val warded = aRunAs(SRD_WIZARD).apply(DndEvent.EffectAdded(ActorId.PLAYER, ward))
        val expected = Sheet.Answer(Option.Id("cast:player:srd52:spell/mage-armor"), "Cast", ALREADY_WARDED)

        // When
        val actual = rowsOf(warded, "Spells").first { it.label == "Mage Armor (1)" }.answer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the wizard warded and a fighter in chain mail beside it the cast still says it is already warded`() {
        // Given
        val warded = aWizardBeside(aRunAs(SRD_FIGHTER).player).apply(mageArmorOn(ActorId.PLAYER))
        val expected = Sheet.Answer(Option.Id("cast:player:srd52:spell/mage-armor"), "Cast", ALREADY_WARDED)

        // When
        val actual = rowsOf(warded, "Spells").first { it.label == "Mage Armor (1)" }.answer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the wizard warded and a wizard friend in no armour not yet warded the cast gives its usual hint`() {
        // Given
        val halfWarded = aWizardBeside(aRunAs(SRD_WIZARD).player).apply(mageArmorOn(ActorId.PLAYER))
        val expected = Sheet.Answer(Option.Id("cast:player:srd52:spell/mage-armor"), "Cast", CAST_HINT)

        // When
        val actual = rowsOf(halfWarded, "Spells").first { it.label == "Mage Armor (1)" }.answer

        // Then
        assertEquals(expected, actual)
    }
}
