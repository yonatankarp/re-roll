package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.spellId
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A condition picked, as Blindness/Deafness's (SRD 5.2.1: a creature failing a Constitution save is Blinded or
// Deafened, the caster's choice, for 1 minute with no Concentration, saving again at the end of each of its turns),
// made up at level 1 so the wizard pregen at level 1 knows it: DC 13, a goblin warrior adding +0. The wizard on 5,5, a
// goblin on 5,1 and another on 9,1.

private val BLINDING = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Blinded), minutes = 1)

private val DEAFENING = Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Deafened), minutes = 1)

private val A_BLINDING = Spell(
    spellId("made-up-blinding"), Spell.Level.of(1), 120,
    Spell.Resolution.Save(Ability.Constitution, Spell.Resolution.Save.OnFail.Picked(listOf(BLINDING, DEAFENING)), moreTargets = 1),
    seen = true,
)

/** The same spell blinding alone, held as the picked one is. */
private val A_BLINDING_ALONE = Spell(
    spellId("made-up-blinding"), Spell.Level.of(1), 120,
    Spell.Resolution.Save(Ability.Constitution, BLINDING, moreTargets = 1),
    seen = true,
)

private val BLINDED_BY_IT: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/made-up-blinding")

private val PICKING = ChooseCondition(ActorId.PLAYER, A_BLINDING.id, GOBLIN, listOf(Condition.Blinded, Condition.Deafened))

/** What the spell leaves on a goblin given [condition] in the first round: a minute, to the wizard's turn ten rounds on. */
private fun given(condition: Condition) = ActiveEffect(
    BLINDED_BY_IT, ActorId.PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded,
    ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Constitution, Dc.of(13)),
)

private fun aWizardKnowing(spell: Spell, level: Int): Actor = thePlayer(SRD_WIZARD).copy(build = wizardPregen(level, levelled = listOf(spell)).built())

/** The wizard at [level] knowing [spell] before the goblins, the [goblin] first, on [whose] turn. */
private fun theWizardFacing(goblin: Actor = aGoblin(), whose: ActorId = ActorId.PLAYER, spell: Spell = A_BLINDING, level: Int = 1): DndState =
    anArena(aWizardKnowing(spell, level) to Square(5, 5), goblin to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1)).atTurnOf(whose)

private fun theGoblinSaving(natural: Int, total: Int = natural, goblin: ActorId = GOBLIN): Occurrence<DndEvent> =
    Occurrence.Own(aSave(goblin, Ability.Constitution, 13, natural, total))

private fun givenTo(condition: Condition) = DndFrame.GiveCondition(ActorId.PLAYER, A_BLINDING.id, GOBLIN, condition)

private val CASTING = TurnChoice.Cast(A_BLINDING.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(0)))

class PickedConditionTest {
    @Test
    fun `a goblin failing its save leaves the wizard to pick its condition, with no concentration begun`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(12) to PICKING

        // When
        val actual = theWizardFacing().played(castingAt(A_BLINDING.id, GOBLIN), 12).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin reaching the dc exactly saves and leaves nothing to pick`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(13) to null

        // When
        val actual = theWizardFacing().played(castingAt(A_BLINDING.id, GOBLIN), 13).let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `cast with a slot a level higher, each of its two foes failing is asked its own condition`() {
        // Given
        val both = DndFrame.CastAt(ActorId.PLAYER, A_BLINDING.id, Spell.Level.of(2), listOf(GOBLIN, GOBLIN_2))
        val expected = listOf(GOBLIN, GOBLIN_2)

        // When
        val actual = ARENA_RULES.runFrame(both, theWizardFacing(level = 3), ScriptedDice(listOf(2, 2))).next
            .mapNotNull { ((it as? Next.Ask)?.decision?.resume as? ChooseCondition)?.target }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the condition answered is given to the goblin`() {
        // Given
        val expected = givenTo(Condition.Deafened)

        // When
        val actual = PICKING.answered(Option.Id("Deafened"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin given blinded is blinded for a minute whatever the wizard concentrates on, saving again at its turns' end`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, given(Condition.Blinded))))

        // When
        val actual = theWizardFacing().played(givenTo(Condition.Blinded)).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin immune to blinded given it is left as it was`() {
        // Given
        val fight = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Blinded)))

        // When
        val actual = fight.played(givenTo(Condition.Blinded), rules = PARTY_RULES).events

        // Then
        assertEquals(emptyList(), actual)
    }

    @Test
    fun `a legendary goblin immune to blinded still spends its resistance, as deafened can be picked`() {
        // Given
        val expected = SLEEP_PAID + theGoblinSaving(12) + aResistanceUsed() to null

        // When
        val actual = theWizardFacing(aLegendaryGoblin(statBlock = legendaryImmuneTo(Condition.Blinded))).played(castingAt(A_BLINDING.id, GOBLIN), 12)
            .let { it.events to it.asked }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blinded goblin saving at the end of its turn is no longer blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(effects = listOf(given(Condition.Blinded))), whose = GOBLIN)
        val expected = listOf(
            theGoblinSaving(15), Occurrence.Own(DndEvent.EffectEnded(GOBLIN, BLINDED_BY_IT, ActorId.PLAYER)), Occurrence.Own(DndEvent.TurnAdvanced),
        )

        // When
        val actual = fight.played(DndFrame.EndTurn, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard's concentration ending leaves the goblin blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(effects = listOf(given(Condition.Blinded))))

        // When
        val actual = fight.afterOwn(listOf(Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER)))).actors.getValue(GOBLIN).has(Condition.Blinded)

        // Then
        assertEquals(true, actual)
    }

    @Test
    fun `the policy blinds a goblin rather than deafening it`() {
        // Given
        val expected = Option.Id("Blinded")

        // When
        val actual = theWizardFacing().conditionPolicy(PICKING, PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy deafens a goblin immune to blinded`() {
        // Given
        val fight = theWizardFacing(aGoblin(statBlock = immuneTo(Condition.Blinded)))
        val expected = Option.Id("Deafened")

        // When
        val actual = fight.conditionPolicy(PICKING, PARTY_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the judge weighs the spell at the condition worth most, as the spell blinding alone`() {
        // Given
        val expected = checkNotNull(theWizardFacing(spell = A_BLINDING_ALONE).worthOfTheTurns(CASTING))

        // When
        val actual = checkNotNull(theWizardFacing().worthOfTheTurns(CASTING))

        // Then
        assertEquals(expected, actual)
    }
}
