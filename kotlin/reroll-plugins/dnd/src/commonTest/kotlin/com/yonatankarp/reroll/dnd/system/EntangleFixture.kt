package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.wizardPregen
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.ENTANGLE
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence

// Entangle in the wizard pregen's hands, as its only levelled spell: a cube of 20 feet round a point within 90 feet,
// spanning 4 by 4 squares, the one aimed at the north-west of its middle four, whose ground is Difficult Terrain while the wizard
// concentrates, each creature in it but the wizard making a Strength save against DC 13 (a goblin warrior adds -1, the
// fighter 5) or Restrained until the wizard's Concentration ends, breaking free with a Strength (Athletics) check. The
// wizard stands on 5,5 on open ground of 30 by 30.

const val ENTANGLE_KEY = "spell:srd52:spell/entangle"

/** Where Entangle's source reads in effects. */
val ENTANGLING = ActiveEffect.Source.ofSpell(ENTANGLE.id)

/** The wizard pregen's build at [level] knowing Entangle as its only levelled spell. */
fun anEntanglingWizardsBuild(level: Int = 1) = wizardPregen(level, levelled = listOf(ENTANGLE)).built()

/** The wizard pregen as the player at [level], knowing Entangle. */
fun anEntanglingWizard(level: Int = 1): Actor = thePlayer(SRD_WIZARD).copy(build = anEntanglingWizardsBuild(level))

/** The entangling wizard on 5,5 taking its turn first, among [others]. */
fun theEntanglingWizardAmong(vararg others: Pair<Actor, Square>, wizard: Actor = anEntanglingWizard()) =
    anArena(wizard to THE_WIZARDS_SQUARE, *others)

/** The player's Entangle aimed at [square]. */
fun entangleAimedAt(square: Square): DndFrame = DndFrame.CastInArea(ActorId.PLAYER, ENTANGLE.id, null, square)

/** [creature]'s Strength save against the wizard's Entangle, rolled [natural] for a [total]. */
fun savingAgainstEntangle(creature: ActorId, natural: Int, total: Int): Occurrence<DndEvent> =
    Occurrence.Own(aSave(creature, Ability.Strength, 13, natural, total))

/** What [caster]'s Entangle of DC [dc] leaves on a creature that fails its save: Restrained, broken free with Athletics. */
fun entangledBy(caster: ActorId = ActorId.PLAYER, dc: Int = 13, round: Int = 11) = ActiveEffect(
    ENTANGLING, caster, ActiveEffect.What.Has(Condition.Restrained), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(caster, round), escape = ActiveEffect.Escape(Skill.Athletics, Dc.of(dc)),
)

/** The rough ground [caster]'s Entangle aimed at [square] leaves on it. */
fun roughGroundOf(square: Square, caster: ActorId = ActorId.PLAYER) = ActiveEffect(
    ENTANGLING, caster, ActiveEffect.What.Changes(Modifier.RoughGround(square, 20)), ActiveEffect.Lasts.WhileConcentrating,
    ActiveEffect.RunsOut(caster, 11),
)

/** [creature] Restrained by the player's Entangle. */
fun entangled(creature: ActorId): Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectAdded(creature, entangledBy()))

/** The player's Entangle roughening the ground round [square]. */
fun roughened(square: Square): Occurrence<DndEvent> = Occurrence.Own(DndEvent.EffectAdded(ActorId.PLAYER, roughGroundOf(square)))

/** What casting Entangle spends of the player's turn: its action, the level 1 slot and the turn's slot. */
val ENTANGLE_PAID: List<Occurrence<DndEvent>> = listOf(
    Occurrence.Own(DndEvent.BudgetSpent(ActorId.PLAYER, Actor.Budget.Part.Action)), slotSpent(1), THE_TURNS_SLOT,
)

/** The player beginning to concentrate on Entangle. */
val ENTANGLE_HELD: Occurrence<DndEvent> = Occurrence.Own(DndEvent.ConcentrationStarted(ActorId.PLAYER, ENTANGLING))
