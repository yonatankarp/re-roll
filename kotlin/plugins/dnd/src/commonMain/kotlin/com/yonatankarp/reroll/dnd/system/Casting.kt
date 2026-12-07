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

// Spells that strike without a roll: offering them, choosing whom they strike, casting them, and their darts.

/**
 * The spells [this] creature can choose to cast on its turn, each in the order known: a spell attack as offered among
 * the [attacks], and a spell that strikes without a roll as [castChoices] offers it.
 */
internal fun Actor.spellChoices(attacks: List<TurnChoice.Use>, state: DndState, rulebook: Rulebook): List<TurnChoice> =
    spells(rulebook).flatMap { spell ->
        when (val resolves = spell.resolves) {
            is Spell.Resolution.Attack -> attacks.filter { it.action == KnownAction.Id.Cast(spell.id) }
            is Automatic -> castChoices(spell, resolves, state, rulebook)
        }
    }

/**
 * The ways [this] creature can cast [spell], which strikes without a roll as [automatic] says, with the action it still
 * has and, for a levelled spell, a slot left: with the slot it would spend, then with each higher slot left when that
 * adds to it. For each slot, as many targets as it then has: darts all at each creature in reach, chosen one by one,
 * or each at the foe with the fewest Hit Points; creatures chosen one by one. None with no creature in reach.
 */
private fun Actor.castChoices(spell: Spell, automatic: Automatic, state: DndState, rulebook: Rulebook): List<TurnChoice.Cast> {
    if (!budget.action || !canCast(spell)) return emptyList()
    val reached = state.inReachOf(this, spell, automatic.side, rulebook)
    if (reached.isEmpty()) return emptyList()
    return (listOf(null) + upcastSlots(spell)).flatMap { slot ->
        val targets = automatic.targetsAbove((slot ?: slotToSpend(spell))?.let(spell::levelsAbove) ?: 0)
        when (targets) {
            is Automatic.Targets.Darts ->
                reached.map { TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(it.id, it.looks(rulebook)), slot) } +
                    TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Choose(targets), slot) +
                    TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.LowestHitPoints, slot)
            is Automatic.Targets.Creatures -> listOf(TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Choose(targets), slot))
        }
    }
}

/**
 * The creatures [caster]'s [spell] can strike on [side], in the Initiative order, within its range and not behind Total
 * Cover: foes still standing that don't have it Charmed and that its side knows of, or its own side, itself and the dying included, but not the
 * dead.
 */
internal fun DndState.inReachOf(caster: Actor, spell: Spell, side: Automatic.Side, rulebook: Rulebook): List<Actor> {
    val charmers = caster.effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }.toSet()
    val known = knownBy(caster.side, rulebook)
    return combat?.order.orEmpty().map(actors::getValue)
        .filter {
            when (side) {
                Automatic.Side.Foes -> it.side != caster.side && !it.isDown && it.id !in charmers && known(it)
                Automatic.Side.Allies -> it.side == caster.side && !it.isDead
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
    val darts = targets is Automatic.Targets.Darts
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

/** What casting a spell that strikes without a roll does: what happens now, and the darts still to strike. */
internal class SpellCast(val events: List<Occurrence<DndEvent>>, val darts: List<DndFrame.Dart>)

/**
 * [caster] casts its [spell], which strikes without a roll, with the [chosen] slot or else the lowest that will do,
 * where [aimed] puts as many darts or creatures as it then has. It spends the action, then the slot, and gives the
 * caster's hiding away. Darts strike one at a time, after; creatures it strikes are given its bonuses there and then,
 * once the caster has begun to concentrate on it, ending any Concentration it had.
 */
internal fun DndState.cast(
    caster: ActorId,
    spell: Spell.Id,
    chosen: Spell.Level?,
    aimed: (Int) -> List<DndFrame.Dart.Aimed>,
): SpellCast {
    val casting = actors.getValue(caster)
    val (known, automatic) = casting.automatic(spell)
    val slot = casting.slotFor(KnownAction.Id.Cast(spell), chosen)
    val aims = aimed(automatic.targetsAbove(slot?.let(known::levelsAbove) ?: 0).count)
    val paid = listOf(DndEvent.BudgetSpent(caster, Actor.Budget.Part.Action)) +
        listOfNotNull(slot?.let { DndEvent.ResourceSpent(caster, spellSlot(it), 1) }) + casting.givenAway()
    return when (automatic.targets) {
        is Automatic.Targets.Darts -> SpellCast(paid.map { Occurrence.Own(it) }, aims.map { DndFrame.Dart(caster, spell, it) })
        is Automatic.Targets.Creatures -> {
            val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell).key)
            val concentrating = listOfNotNull(casting.concentratingOn?.let { DndEvent.ConcentrationEnded(caster) }) +
                DndEvent.ConcentrationStarted(caster, source)
            val given = aims.flatMap { aim ->
                val target = when (aim) {
                    is DndFrame.Dart.Aimed.At -> aim.target
                    DndFrame.Dart.Aimed.LowestHitPoints -> error("$spell strikes creatures chosen, not the weakest")
                }
                automatic.bonuses.map { bonus ->
                    val effect = ActiveEffect(
                        source, caster, ActiveEffect.What.Changes(Modifier.Adds(bonus)), ActiveEffect.Lasts.WhileConcentrating,
                    )
                    DndEvent.EffectAdded(target, effect)
                }
            }
            SpellCast((paid + concentrating + given).map { Occurrence.Own(it) }, emptyList())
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
        is Spell.Resolution.Attack -> error("$id makes a spell attack")
    }
}
