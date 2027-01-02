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
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature's Concentration ends the moment it has the Incapacitated condition, or one that includes it (Paralyzed,
// Petrified, Stunned, Unconscious), in a fight's step or as a condition the story left takes hold when a fight starts;
// a condition that does not incapacitate leaves it concentrating. A hold of two foes and a snare of one, made up at
// level 1 so the wizard pregen knows them: a foe within 90 feet makes a Wisdom save against DC 13 (a goblin warrior adds
// -1) or is Paralyzed, or Restrained, while the wizard concentrates. The wizard on 5,5, a goblin on 5,1, another on 9,1.

private val A_HOLD = Spell(
    spellId("made-up-hold"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Paralyzed)), targets = 2),
    concentration = 1,
)

private val A_SNARE = Spell(
    spellId("made-up-snare"), Spell.Level.of(1), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Restrained))),
    concentration = 1,
)

/** A made-up spell that leaves a foe failing its Wisdom save against DC 13 with [condition] while the wizard concentrates. */
private fun aSpellLeaving(condition: Condition, name: String) = Spell(
    spellId(name), Spell.Level.of(1), 90,
    Spell.Resolution.Save(Ability.Wisdom, Spell.Resolution.Save.OnFail.Afflicts(listOf(condition))),
    concentration = 1,
)

private val A_SLUMBER = aSpellLeaving(Condition.Unconscious, "made-up-slumber")

private val A_STONING = aSpellLeaving(Condition.Petrified, "made-up-stoning")

private val A_DAZE = aSpellLeaving(Condition.Incapacitated, "made-up-daze")

private val HOLDING: ActiveEffect.Source = ActiveEffect.Source.of("spell:srd52:spell/made-up-hold")

/** What the goblin was concentrating on before the wizard's spell. */
private val THE_GOBLINS_OWN: ActiveEffect.Source = ActiveEffect.Source.of("test:effect")

/** The paralysis the hold leaves on a goblin failing its save in the first round. */
private val PARALYZED = ActiveEffect(
    HOLDING, ActorId.PLAYER, ActiveEffect.What.Has(Condition.Paralyzed), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(ActorId.PLAYER, 11), repeats = ActiveEffect.RepeatedSave(Ability.Wisdom, Dc.of(13)),
)

/** The wizard knowing the hold and the snare, on its turn, facing two goblins each concentrating on its own effect. */
private fun theWizardFacingConcentratingGoblins(): DndState = anArena(
    thePlayer(SRD_WIZARD).copy(build = wizardPregen(1, levelled = listOf(A_HOLD, A_SNARE, A_SLUMBER, A_STONING, A_DAZE)).built()) to Square(5, 5),
    aGoblin().copy(concentratingOn = THE_GOBLINS_OWN) to Square(5, 1),
    aGoblin(GOBLIN_2).copy(concentratingOn = THE_GOBLINS_OWN) to Square(9, 1),
)

/** What the first goblin concentrates on once [spell] is cast at it and it fails its save. */
private fun theGoblinsConcentrationAfter(spell: Spell): ActiveEffect.Source? =
    theWizardFacingConcentratingGoblins().played(castingAt(spell.id, GOBLIN), 2).state.actors.getValue(GOBLIN).concentratingOn

/** The hold cast at both goblins. */
private val HOLDING_BOTH = DndFrame.CastAt(ActorId.PLAYER, A_HOLD.id, null, listOf(GOBLIN, GOBLIN_2))

/** [goblin] failing its save against the hold and held, its Concentration lost as the paralysis lands. */
private fun heldLosingConcentration(goblin: ActorId): List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(aSave(goblin, Ability.Wisdom, 13, 2, 1)),
    Occurrence.Own(DndEvent.EffectAdded(goblin, PARALYZED)),
    Occurrence.Own(DndEvent.ConcentrationEnded(goblin)),
)

private fun endsConcentration(occurrence: Occurrence<DndEvent>): Boolean = (occurrence as? Occurrence.Own)?.event is DndEvent.ConcentrationEnded

/** The fighter's run, the fighter concentrating, once the story has left it [condition] for its next fight. */
private fun aConcentratingFighterLeft(condition: Condition): DndState =
    aRunAs(SRD_FIGHTER).after(listOf(Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, THE_GOBLINS_OWN))))
        .let { it.after(THE_RULES.applyEffect(DndEffect.StoryCondition(condition), it, ScriptedDice(emptyList())).events) }

/** The roadside fight begun from [this] run: what it does, the player rolling Initiative first, then the two goblins. */
private fun DndState.beginning(): List<Occurrence<DndEvent>> =
    THE_RULES.startEncounter(ROADSIDE_FIGHT, NO_WAY_OUT, this, ScriptedDice(listOf(15, 4, 12, 9, 7, 3))).events

class IncapacitatedConcentrationTest {
    @Test
    fun `each concentrating goblin paralyzed by a spell loses its concentration once as its paralysis lands`() {
        // Given
        val expected = SLEEP_PAID + Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, HOLDING)) +
            heldLosingConcentration(GOBLIN) + heldLosingConcentration(GOBLIN_2)

        // When
        val actual = theWizardFacingConcentratingGoblins().played(HOLDING_BOTH, 2, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin restrained by a spell keeps concentrating`() {
        // Given
        val expected = THE_GOBLINS_OWN

        // When
        val actual = theGoblinsConcentrationAfter(A_SNARE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin put to sleep by a spell loses its concentration`() {
        // Given
        val expected: ActiveEffect.Source? = null

        // When
        val actual = theGoblinsConcentrationAfter(A_SLUMBER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin turned to stone by a spell loses its concentration`() {
        // Given
        val expected: ActiveEffect.Source? = null

        // When
        val actual = theGoblinsConcentrationAfter(A_STONING)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a concentrating goblin left incapacitated by a spell loses its concentration`() {
        // Given
        val expected: ActiveEffect.Source? = null

        // When
        val actual = theGoblinsConcentrationAfter(A_DAZE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step that breaks a concentration keeps the frames it runs next`() {
        // Given
        val expected = listOf<Next<DndFrame, DndResume>>(Next.Run(DndFrame.EndTurn))
        val step = SystemResult<DndEvent, DndFrame, DndResume>(events = listOf(Occurrence.Own(DndEvent.EffectAdded(GOBLIN, PARALYZED))), next = expected)

        // When
        val actual = theWizardFacingConcentratingGoblins().concentrationBroken(step).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stun the story left breaks its bearer's concentration once as it takes hold when the fight starts`() {
        // Given
        val expected = Occurrence.Own(DndEvent.ConcentrationEnded(ActorId.PLAYER)) to 1

        // When
        val begun = aConcentratingFighterLeft(Condition.Stunned).beginning()
        val next = begun.zipWithNext().first { (it, _) -> ((it as? Occurrence.Own)?.event as? DndEvent.EffectAdded)?.actor == ActorId.PLAYER }.second
        val actual = next to begun.count(::endsConcentration)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison the story left does not break its bearer's concentration when the fight starts`() {
        // Given
        val expected = false

        // When
        val actual = aConcentratingFighterLeft(Condition.Poisoned).beginning().any(::endsConcentration)

        // Then
        assertEquals(expected, actual)
    }
}
