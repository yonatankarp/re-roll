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
// against DC 13 (a goblin warrior adds -1) or is Poisoned, and Unconscious while Poisoned in this way, while the wizard
// concentrates, a minute at most, saving again at the end of each of its turns. The sleep is given with its tie to the
// poison, so a cure of the poison ends it; a creature immune to being Poisoned never has it. The wizard on 5,5, a
// goblin on 5,1 and another on 9,1.

private val A_SLEEPING_VENOM = Spell(
    spellId("made-up-sleeping-venom"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(
        Ability.Wisdom,
        Spell.Resolution.Save.OnFail.Afflicts(
            listOf(Condition.Poisoned, Condition.Unconscious), endsWith = mapOf(Condition.Unconscious to Condition.Poisoned),
        ),
    ),
    concentration = 1,
)

private val VENOM: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/made-up-sleeping-venom")

/** [condition] as the venom leaves it on a goblin failing its save in the first round, lasting while it has [endsWith]. */
private fun theVenoms(condition: Condition, endsWith: Condition? = null): Occurrence<DndEvent> = Occurrence.Own(
    DndEvent.EffectAdded(
        GOBLIN,
        ActiveEffect(
            VENOM, ActorId.PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.WhileConcentrating,
            ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13)),
            endsWith = endsWith,
        ),
    ),
)

/** The wizard knowing the venom, on its turn, before the [goblin] and another goblin. */
private fun theWizardFacing(goblin: Actor): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_SLEEPING_VENOM)).built()) to Square(5, 5),
    goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
).atTurnOf(ActorId.PLAYER)

private val THE_GOBLIN_FAILING: Occurrence<DndEvent> = Occurrence.Own(aSave(GOBLIN, Ability.Wisdom, 13, 2, 1))

private val THE_WIZARD_CONCENTRATING: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, VENOM))

class TiedAfflictionTest {
    @Test
    fun `a goblin failing its save is poisoned, and unconscious while poisoned`() {
        // Given
        val expected = SLEEP_PAID + THE_WIZARD_CONCENTRATING + THE_GOBLIN_FAILING + theVenoms(Condition.Poisoned) +
            theVenoms(Condition.Unconscious, endsWith = Condition.Poisoned)

        // When
        val actual = theWizardFacing(aGoblin()).played(castingAt(A_SLEEPING_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to being poisoned is not made unconscious while poisoned either`() {
        // Given
        val expected = SLEEP_PAID + THE_WIZARD_CONCENTRATING + THE_GOBLIN_FAILING

        // When
        val actual = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Poisoned)))
            .played(castingAt(A_SLEEPING_VENOM.id, GOBLIN), 2).events

        // Then
        assertEquals(expected, actual)
    }
}
