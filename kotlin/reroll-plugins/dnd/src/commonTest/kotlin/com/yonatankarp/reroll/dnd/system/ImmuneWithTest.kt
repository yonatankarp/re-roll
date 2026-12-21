package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A venom made up as a level 1 hold, so the wizard pregen at level 1 knows it: a foe within 90 feet makes a Wisdom save
// against DC 13 (a goblin warrior adds -1) or is Poisoned and Unconscious while the wizard concentrates, a minute at
// most, saving again at the end of each of its turns. A creature immune to being Poisoned is not made Unconscious
// either, as a venom's sleep comes with its poison. The wizard on 5,5, a goblin on 5,1 and another on 9,1.

private val A_VENOM = Spell(
    spellId("made-up-venom"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Poisoned, Condition.Unconscious), immuneWith = mapOf(Condition.Unconscious to Condition.Poisoned),
        ),
    ),
    concentration = 1,
)

/** The venom blinding as well, which a creature immune to being Poisoned is not kept from. */
private val A_BLINDING_VENOM = Spell(
    spellId("made-up-blinding-venom"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Blinded, Condition.Unconscious), immuneWith = mapOf(Condition.Unconscious to Condition.Poisoned),
        ),
    ),
    concentration = 1,
)

private val VENOM: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/made-up-venom")

/** [condition] as the venom ([from]) leaves it on a goblin failing its save in the first round. */
private fun theVenoms(condition: Condition, from: ActiveEffect.Source = VENOM): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.EffectAdded(
        GOBLIN,
        ActiveEffect(
            from, ActorId.PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.WhileConcentrating,
            ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13)),
        ),
    ),
)

/** The wizard knowing the venom, on its turn, before the [goblin] and another goblin. */
private fun theWizardFacing(goblin: Actor): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_VENOM, A_BLINDING_VENOM)).built()) to Square(5, 5),
    goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
).atTurnOf(ActorId.PLAYER)

private val THE_GOBLIN_FAILING: Occurrence<DndEvent> = Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, 2, 1))

private val THE_WIZARD_CONCENTRATING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, VENOM))

class ImmuneWithTest {
    @Test
    fun `a goblin failing its save against the venom is poisoned and unconscious`() {
        // Given
        val expected = SLEEP_PAID + THE_WIZARD_CONCENTRATING + THE_GOBLIN_FAILING + theVenoms(Condition.Poisoned) +
            theVenoms(Condition.Unconscious)

        // When
        val actual = theWizardFacing(aGoblin()).played(castingAt(A_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being poisoned is not made unconscious by the venom either`() {
        // Given
        val expected = SLEEP_PAID + THE_WIZARD_CONCENTRATING + THE_GOBLIN_FAILING

        // When
        val actual = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Poisoned))).played(castingAt(A_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being unconscious is still poisoned by the venom`() {
        // Given
        val expected = SLEEP_PAID + THE_WIZARD_CONCENTRATING + THE_GOBLIN_FAILING + theVenoms(Condition.Poisoned)

        // When
        val actual = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Unconscious))).played(castingAt(A_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being poisoned is still blinded by a venom that also blinds`() {
        // Given
        val blinding = ActiveEffect.Source.of("spell:srd52:spell/made-up-blinding-venom")
        val expected = SLEEP_PAID + Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, blinding)) + THE_GOBLIN_FAILING +
            theVenoms(Condition.Blinded, blinding)

        // When
        val actual = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Poisoned)))
            .played(castingAt(A_BLINDING_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the venom at a lone goblin immune to being poisoned is worth nothing to the party's judge`() {
        // Given
        val wizard = aCompanion(pregen = SRD_WIZARD, build = wizardPregen(1, levelled = listOf(A_VENOM)).built())
        val fight = theCompanionAmong(wizard, aGoblin(goblinNumbered(1), statBlock = immuneTo(Condition.Poisoned)) to Square(5, 1))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(TurnChoice.Cast(A_VENOM.id, TurnChoice.Cast.Aim.At(goblinNumbered(1), TurnChoice.Use.Looks.HitPoints(0))))

        // Then
        assertEquals(expected, actual)
    }
}
