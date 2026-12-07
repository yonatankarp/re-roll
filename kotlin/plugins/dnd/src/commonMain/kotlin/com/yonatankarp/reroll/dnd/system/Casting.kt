package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Cover
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Spells cast without an attack roll: offering them, choosing whom they strike, casting them, and their darts.

/**
 * The spells [this] creature can choose to cast on its turn, each in the order known: a spell attack as offered among
 * the [attacks], and a spell cast without an attack roll as [castChoices] offers it.
 */
internal fun Actor.spellChoices(attacks: List<TurnChoice.Use>, state: DndState, rulebook: Rulebook): List<TurnChoice> =
    spells(rulebook).flatMap { spell ->
        when (spell.resolves) {
            is Spell.Resolution.Attack -> attacks.filter { it.action == KnownAction.Id.Cast(spell.id) }
            is Spell.Resolution.Save, is Automatic -> castChoices(spell, state, rulebook)
        }
    }

/**
 * The ways [this] creature can cast [spell], cast without an attack roll, with the part of its turn the spell spends
 * still left and, for a levelled spell, a slot it may spend: with the slot it would spend, then with each higher slot
 * left when that adds to it. For each slot, as many targets as it then has: darts all at each creature in reach, chosen
 * one by one, or each at the foe with the fewest Hit Points; one creature at each in reach; several creatures chosen
 * one by one. None with no creature in reach.
 */
private fun Actor.castChoices(spell: Spell, state: DndState, rulebook: Rulebook): List<TurnChoice.Cast> {
    if (!canCastNow(spell)) return emptyList()
    val reached = state.inReachOf(this, spell, spell.side, rulebook)
    if (reached.isEmpty()) return emptyList()
    return (listOf(null) + upcastSlots(spell)).flatMap { slot ->
        val targets = spell.targetsAbove((slot ?: slotToSpend(spell))?.let(spell::levelsAbove) ?: 0)
        val each = reached.map { TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(it.id, it.looks(rulebook)), slot) }
        when (targets) {
            is Spell.Targets.Darts ->
                each + TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Choose(targets), slot) +
                    TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.LowestHitPoints, slot)
            is Spell.Targets.Creatures ->
                if (targets.count == 1) each else listOf(TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Choose(targets), slot))
        }
    }
}

/** Which side of its caster [this] spell, cast without an attack roll, strikes: a saving throw's is a foe. */
internal val Spell.side: Spell.Side
    get() = when (val resolves = resolves) {
        is Automatic -> resolves.side
        is Spell.Resolution.Save -> Spell.Side.Foes
        is Spell.Resolution.Attack -> error("$id strikes with a spell attack")
    }

/** What [this] spell, cast without an attack roll, strikes cast [levelsAbove] its own level: a saving throw's, one creature. */
internal fun Spell.targetsAbove(levelsAbove: Int): Spell.Targets = when (val resolves = resolves) {
    is Automatic -> resolves.targetsAbove(levelsAbove)
    is Spell.Resolution.Save -> Spell.Targets.Creatures(1)
    is Spell.Resolution.Attack -> error("$id strikes with a spell attack")
}

/**
 * The creatures [caster]'s [spell] can strike on [side], in the Initiative order, within its range and not behind Total
 * Cover: foes still standing that don't have it Charmed and that its side knows of, or its own side, itself and the
 * dying included, but not the dead.
 */
internal fun DndState.inReachOf(caster: Actor, spell: Spell, side: Spell.Side, rulebook: Rulebook): List<Actor> {
    val charmers = caster.effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }.toSet()
    val known = knownBy(caster.side, rulebook)
    return combat?.order.orEmpty().map(actors::getValue)
        .filter {
            when (side) {
                Spell.Side.Foes -> it.side != caster.side && !it.isDown && it.id !in charmers && known(it)
                Spell.Side.Allies -> it.side == caster.side && !it.isDead
            }
        }
        .filter { feetBetween(caster, it) <= spell.range && coverAgainst(caster, it) != Cover.Total }
}

/**
 * Who [frame]'s caster adds to or takes back from those its spell strikes, among the creatures in reach now; the
 * decision is told apart by the round, the spell, how many it strikes and those picked.
 */
internal fun DndState.targetsToPick(frame: DndFrame.ChooseTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val caster = actors.getValue(frame.actor)
    val (spell, automatic) = caster.automatic(frame.spell)
    val targets = automatic.targetsAbove((frame.slot ?: caster.slotToSpend(spell))?.let(spell::levelsAbove) ?: 0)
    val darts = targets is Spell.Targets.Darts
    val candidates = inReachOf(caster, spell, automatic.side, rulebook).map { PickTargets.Candidate(it.id, it.hp) }
    val pick = PickTargets(frame.actor, frame.spell, frame.slot, candidates, targets.count, darts, frame.picked)
    val key = KnownAction.Id.Cast(frame.spell).key
    val count = targets.count
    val asked = if (darts) "where each of $count goes" else "up to $count targets"
    return Decision(
        "dnd5.5e:targets:${frame.actor.value}:${combat?.round ?: 0}|$key|$count|${frame.picked.joinToString(",") { it.value }}",
        frame.actor,
        "$key: choose $asked (${frame.picked.size} of $count).",
        pick.options,
        pick,
    )
}

/** What casting a spell without an attack roll does: what happens now, and the darts still to strike. */
internal class SpellCast(val events: List<Occurrence<DndEvent>>, val darts: List<DndFrame.Dart>)

/**
 * [caster] casts its [spell], cast without an attack roll, with the [chosen] slot or else the lowest that will do,
 * where [aimed] puts as many darts or creatures as it then has. It spends the part of the turn its casting time
 * spends, then the slot, and gives the caster's hiding away. Darts strike one at a time, after. A saving throw's
 * damage is rolled first, then its target saves. Creatures it strikes are healed, or given its bonuses once the caster
 * has begun to concentrate on it, ending any Concentration it had.
 */
internal fun DndState.cast(
    caster: ActorId,
    spell: Spell.Id,
    chosen: Spell.Level?,
    rulebook: Rulebook,
    dice: Dice,
    aimed: (Int) -> List<DndFrame.Dart.Aimed>,
): SpellCast {
    val casting = actors.getValue(caster)
    val known = checkNotNull(casting.spellOf(KnownAction.Id.Cast(spell))) { "${caster.value} knows no spell $spell" }
    val slot = casting.slotFor(KnownAction.Id.Cast(spell), chosen)
    val levels = slot?.let(known::levelsAbove) ?: 0
    val aims = aimed(known.targetsAbove(levels).count)
    val paid = (
        listOf(DndEvent.BudgetSpent(caster, known.castingTime.part)) +
            slot?.let { casting.slotSpent(it, this) }.orEmpty() + casting.givenAway()
        ).map { Occurrence.Own(it) }
    val chosenTargets = {
        aims.map { aim ->
            when (aim) {
                is DndFrame.Dart.Aimed.At -> aim.target
                DndFrame.Dart.Aimed.LowestHitPoints -> error("$spell strikes creatures chosen, not the weakest")
            }
        }
    }
    return when (val resolves = known.resolves) {
        is Spell.Resolution.Attack -> error("$spell strikes with a spell attack")
        is Spell.Resolution.Save ->
            SpellCast(paid + chosenTargets().flatMap { savedAgainst(casting, known, resolves, it, rulebook, dice) }, emptyList())
        is Automatic -> when (resolves.targets) {
            is Spell.Targets.Darts ->
                SpellCast(paid, aims.map { DndFrame.Dart(caster, spell, it) })
            is Spell.Targets.Creatures -> {
                val healing = resolves.healing
                val struck = if (healing != null) {
                    chosenTargets().flatMap { healedBy(casting, healing, levels, it, rulebook, dice) }
                } else {
                    blessed(casting, spell, resolves, chosenTargets())
                }
                SpellCast(paid + struck.map { Occurrence.Own(it) }, emptyList())
            }
        }
    }
}

/**
 * [caster] begins to concentrate on its [spell], ending any Concentration it had, and gives each of the [targets] each
 * of its bonuses, attack rolls first, for as long as it keeps Concentration.
 */
private fun blessed(caster: Actor, spell: Spell.Id, automatic: Automatic, targets: List<ActorId>): List<DndEvent> {
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell).key)
    val concentrating = listOfNotNull(caster.concentratingOn?.let { DndEvent.ConcentrationEnded(caster.id) }) +
        DndEvent.ConcentrationStarted(caster.id, source)
    return concentrating + targets.flatMap { target ->
        automatic.bonuses.map { bonus ->
            val effect = ActiveEffect(
                source, caster.id, ActiveEffect.What.Changes(Modifier.Adds(bonus)), ActiveEffect.Lasts.WhileConcentrating,
            )
            DndEvent.EffectAdded(target, effect)
        }
    }
}

/**
 * [frame]'s dart strikes: at the creature it was aimed at, or once that is down at the caster's first foe still
 * standing in the Initiative order; or at the foe with the fewest Hit Points it was sent to find. Its damage is rolled
 * and dealt as any is; with no foe left standing it strikes nothing.
 */
internal fun DndState.dartStruck(frame: DndFrame.Dart, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val caster = actors.getValue(frame.caster)
    val standing = combat?.order.orEmpty().map(actors::getValue).filter { it.side != caster.side && !it.isDown }
    val target = when (val aimed = frame.aimed) {
        is DndFrame.Dart.Aimed.At -> actors.getValue(aimed.target).takeUnless { it.isDown } ?: standing.firstOrNull()
        DndFrame.Dart.Aimed.LowestHitPoints -> {
            val charmers = caster.effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }
            standing.filter { it.id !in charmers && coverAgainst(caster, it) != Cover.Total }.minByOrNull { it.hp }
        }
    } ?: return emptyList()
    val damage = checkNotNull(caster.automatic(frame.spell).second.damage) { "${frame.spell}'s darts deal damage" }
    val rolled = damage.amount.roll(caster.numbers(rulebook), dice, times = 1)
    return dealt(target.id, mapOf(damage.type to rolled), critical = false, rulebook)
}

/** The spell [this] creature knows by [id], which strikes without a roll, and how. */
internal fun Actor.automatic(id: Spell.Id): Pair<Spell, Automatic> {
    val spell = checkNotNull(spellOf(KnownAction.Id.Cast(id))) { "${this.id.value} knows no spell $id" }
    return when (val resolves = spell.resolves) {
        is Automatic -> spell to resolves
        is Spell.Resolution.Attack, is Spell.Resolution.Save -> error("$id strikes with a roll")
    }
}
