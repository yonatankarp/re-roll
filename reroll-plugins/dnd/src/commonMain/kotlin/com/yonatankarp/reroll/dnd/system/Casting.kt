package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.Deed
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Automatic
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.kernel.system.SystemResult

// Spells cast without an attack roll: offering them, choosing whom they strike, casting them, and their darts.

/**
 * The spells [this] creature can choose to cast on its turn: first those a feature lets it cast without a slot
 * ([freeCastChoices]), then each in the order known, a spell attack as offered among the [attacks] and its beams spread
 * as [spreadChoices] offers them, and a spell cast without an attack roll as [castChoices] offers it, then the moves of
 * its mark ([markMoves]). None is cast without its costly components ([hasMaterialFor]), nor with its hands too full
 * ([handsTooFullFor]), nor one cast only between fights ([spellsInAFight]).
 */
internal fun Actor.spellChoices(attacks: List<TurnChoice.Use>, state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val known = spellsInAFight(rulebook)
    fun castable(spell: Spell) = state.hasMaterialFor(this, spell, rulebook) && !handsTooFullFor(spell, rulebook)
    return known.filter(::castable).flatMap { freeCastChoices(it, state, rulebook) } + known.flatMap { spell ->
        when {
            !castable(spell) -> emptyList()
            spell.resolves is Spell.Resolution.Attack -> attacks.filter { it.action == KnownAction.Id.Cast(spell.id) }.let { it + spreadChoices(spell.id, it) }
            spell.resolves is Spell.Resolution.Save && spell.resolves.area != null -> areaChoices(spell, state, rulebook)
            else -> castChoices(spell, state, rulebook)
        } + markMoves(spell, state, rulebook)
    }
}

/**
 * Casting [spell], a spell attack of two or more beams, with each beam at a foe chosen one by one, any foe again, once
 * for each slot one of its [attacks] is offered with, where they reach two foes or more.
 */
private fun Actor.spreadChoices(spell: Spell.Id, attacks: List<TurnChoice.Use>): List<TurnChoice.Cast> =
    if (attacks.distinctBy { it.target }.size < 2) {
        emptyList()
    } else {
        attacks.distinctBy { it.slot }.mapNotNull { use ->
            val beams = beamsOf(use.action, slotFor(use.action, use.slot))
            if (beams < 2) null else TurnChoice.Cast(spell, TurnChoice.Cast.Aim.Choose(Spell.Targets.Darts(beams)), use.slot)
        }
    }

/**
 * Casting [spell], whose area is aimed next, while the part of the turn it spends and a slot are left and a foe is in
 * reach: with the slot it would spend, then with each higher slot left when that adds to it.
 */
private fun Actor.areaChoices(spell: Spell, state: DndState, rulebook: Rulebook): List<TurnChoice.Cast> =
    if (canCastNow(spell) && state.inReachOf(this, spell, Spell.Side.Foes, rulebook).isNotEmpty()) {
        (listOf(null) + upcastSlots(spell)).map { TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Area, it) }
    } else {
        emptyList()
    }

/**
 * Casting [spell] without a slot, where a feature lets [this] creature now ([canCastFreeNow]): at each creature in
 * reach, for a spell that strikes one creature without an attack roll or a saving throw, as Hunter's Mark; none for
 * any other spell.
 */
private fun Actor.freeCastChoices(spell: Spell, state: DndState, rulebook: Rulebook): List<TurnChoice.Cast> {
    val resolves = spell.resolves
    if (resolves !is Automatic || resolves.targetsAbove(0) != Spell.Targets.Creatures(1) || !canCastFreeNow(spell, rulebook)) {
        return emptyList()
    }
    return state.inReachOf(this, spell, spell.side, rulebook).map {
        TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(it.id, it.looks(rulebook)), free = true)
    }
}

/**
 * The ways [this] creature can cast [spell], cast without an attack roll, with the part of its turn the spell spends
 * still left and, for a levelled spell, a slot it may spend: with the slot it would spend, then with each higher slot
 * left when that adds to it. For each slot, as many targets as it then has: darts all at each creature in reach, chosen
 * one by one, or spread at the cast by its foes' Hit Points ([picksOf]); one creature at each in reach; several creatures chosen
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

/**
 * What [this] spell, cast without an attack roll, strikes cast [levelsAbove] its own level: a saving throw's, one
 * creature and those a higher slot adds.
 */
internal fun Spell.targetsAbove(levelsAbove: Int): Spell.Targets = when (val resolves = resolves) {
    is Automatic -> resolves.targetsAbove(levelsAbove)
    is Spell.Resolution.Save -> resolves.targetsAbove(levelsAbove)
    is Spell.Resolution.Attack -> error("$id strikes with a spell attack")
}

/**
 * The creatures [caster]'s [spell] can strike on [side], within its range at the caster's cantrip tier ([inReach]): of
 * one of its creature types, where it names any ([creatureType]; a stat block that prints none is of none), for a spell
 * that gives a form, those with a form to take ([takesAFormOf]), for one that strikes only creatures its caster can
 * see, those it sees itself ([seesCreature]), whatever its allies see, and for one that makes the dying Stable, only
 * those dying and not Stable yet.
 */
internal fun DndState.inReachOf(caster: Actor, spell: Spell, side: Spell.Side, rulebook: Rulebook): List<Actor> {
    val feet = spell.rangeAt(caster.build?.let { CantripTier.at(it.level) } ?: CantripTier.BelowFive)
    return (spell.revival?.let { revivable(caster, feet, it) } ?: inReach(caster, feet, side, rulebook))
        .filter { spell.creatureTypes.isEmpty() || it.creatureType(rulebook) in spell.creatureTypes }
        .filter { it.takesAFormOf(spell, rulebook) }
        .filter(choosableBy(caster, spell, rulebook))
        .filter { !spell.stabilizes || it.canBeStabilized }
}

/** Whether [this] spell makes the dying Stable. */
internal val Spell.stabilizes: Boolean
    get() = (resolves as? Automatic.Gives)?.gift == Automatic.Stabilize

/** Whether [this] creature is a dying party member, neither dead nor Stable yet. */
internal val Actor.canBeStabilized: Boolean
    get() = side == Actor.Side.Party && isDown && !isDead && !isStable

/** What [this] spell gives those it strikes when it brings the dead back: null for any other spell. */
internal val Spell.revival: Automatic.Revival?
    get() = ((resolves as? Automatic.Gives)?.gift as? Automatic.Revival)

/**
 * The members of [caster]'s side that died in this fight fewer than [revival]'s rounds ago, within [feet] and not
 * behind Total Cover, in the Initiative order; none that something keeps from regaining Hit Points.
 */
// shortcut: a death is kept only for the fight it happened in, so the minute ends with the fight; keep it beyond once
// time between a fight's end and what comes next is counted (#312 B3).
private fun DndState.revivable(caster: Actor, feet: Int, revival: Automatic.Revival): List<Actor> {
    val fight = combat ?: return emptyList()
    return fight.order.map(actors::getValue).filter { dead ->
        val died = fight.died[dead.id]
        died != null && dead.side == caster.side && fight.round - died < revival.withinRounds && !dead.cannotHeal &&
            feetBetween(caster, dead) <= feet && coverAgainst(caster, dead) != Cover.Total
    }
}

/** Whether [caster] may choose a creature for [spell]: any, or for a spell of creatures it must see, one it sees itself. */
internal fun DndState.choosableBy(caster: Actor, spell: Spell, rulebook: Rulebook): (Actor) -> Boolean =
    { !spell.seen || seesCreature(caster, it, rulebook) }

/**
 * The creatures [caster] can strike on [side] within [feet], in the Initiative order, not behind Total Cover: the foes
 * it may harm ([foeOf]), its own side, itself and the dying included, but not the dead, or itself alone.
 */
internal fun DndState.inReach(caster: Actor, feet: Int, side: Spell.Side, rulebook: Rulebook): List<Actor> =
    onSide(caster, side, rulebook).filter { feetBetween(caster, it) <= feet && coverAgainst(caster, it) != Cover.Total }

/**
 * The creatures on [caster]'s [side] in the fight, in the Initiative order, wherever they stand: the foes it may harm
 * ([foeOf]), its own side, itself and the dying included, but not the dead, or itself alone.
 */
internal fun DndState.onSide(caster: Actor, side: Spell.Side, rulebook: Rulebook): List<Actor> {
    val foe = foeOf(caster, rulebook)
    return combat?.order.orEmpty().map(actors::getValue).filter {
        when (side) {
            Spell.Side.Foes -> foe(it)
            Spell.Side.Allies -> it.side == caster.side && !it.isDead
            Spell.Side.OtherAllies -> it.side == caster.side && !it.isDead && it.id != caster.id
            Spell.Side.Itself -> it.id == caster.id
        }
    }
}

/**
 * Who [frame]'s caster adds to or takes back from those its spell strikes, among the creatures in reach now, or for foes
 * kept together those [keptWith] the ones picked (taking back the first takes back those only it kept near); the
 * decision is told apart by the round, the spell, how many it strikes and those picked.
 */
internal fun DndState.targetsToPick(frame: DndFrame.ChooseTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val caster = actors.getValue(frame.actor)
    if (caster.spellAttackOf(KnownAction.Id.Cast(frame.spell)) != null) return beamsToPick(caster, frame, rulebook)
    val spell = caster.picked(frame.spell)
    val targets = spell.targetsAbove((frame.slot ?: caster.slotToSpend(spell))?.let(spell::levelsAbove) ?: 0)
    val darts = when (targets) {
        is Spell.Targets.Darts -> true
        is Spell.Targets.Creatures -> false
    }
    val together = (spell.resolves as? Spell.Resolution.Save)?.together
    val picked = together?.let { keptPicks(caster, spell, it, frame.picked, rulebook) } ?: frame.picked
    val reached = together?.let { keptWith(caster, spell, it, picked, rulebook) } ?: inReachOf(caster, spell, spell.side, rulebook)
    val candidates = reached.map { PickTargets.Candidate(it.id, it.hp) }
    return pickDecision(PickTargets(frame.actor, Picking.OfSpell(frame.spell, frame.slot), candidates, targets.count, darts, picked))
}

/**
 * Where each beam of [frame]'s spell attack goes, one by one: at any foe its attack reaches ([foesInReach]), as often as
 * it likes, as many as it makes with its slot.
 */
private fun DndState.beamsToPick(caster: Actor, frame: DndFrame.ChooseTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val action = KnownAction.Id.Cast(frame.spell)
    val attack = caster.knownActions(rulebook).single { it.id == action }
    val candidates = caster.foesInReach(attack, this, rulebook).map { PickTargets.Candidate(it.id, it.hp) }
    val beams = caster.beamsOf(action, caster.slotFor(action, frame.slot))
    return pickDecision(PickTargets(frame.actor, Picking.OfSpell(frame.spell, frame.slot), candidates, beams, darts = true, frame.picked))
}

/**
 * The decision of who [pick]'s creature adds or takes back next; it is told apart by the round, what it picks for, how
 * many it picks and those picked.
 */
internal fun DndState.pickDecision(pick: PickTargets): Decision<DndFrame, DndResume> {
    val count = pick.count
    val asked = if (pick.darts) "where each of $count goes" else "up to $count targets"
    return Decision(
        "dnd5.5e:targets:${pick.actor.value}:${combat?.round ?: 0}|${pick.picking.key}|$count|${pick.picked.joinToString(",") { it.value }}",
        pick.actor,
        "${pick.picking.name}: choose $asked (${pick.picked.size} of $count).",
        pick.options,
        pick,
    )
}

/**
 * What casting a spell without an attack roll does: what happens now ([events]), then the [darts] still to strike, one by
 * one, after the wards offered against them, and what its caster is then [asked] to pick for each creature it struck: the
 * command a creature that failed its save follows, the form it takes, or the ability a mark hinders.
 */
private fun spellCast(
    events: List<Occurrence<DndEvent>>,
    darts: List<DndFrame> = emptyList(),
    asked: List<Decision<DndFrame, DndResume>> = emptyList(),
): SystemResult<DndEvent, DndFrame, DndResume> =
    SystemResult(events = events, next = darts.map { Next.Run(it) } + asked.map { Next.Ask(it) })

/**
 * [caster] casts its [spell], cast without an attack roll, with the [chosen] slot or else the lowest that will do,
 * where [aimed] puts as many darts or creatures as it then has. It spends the slot, or the use of the feature that
 * lets it be cast without one, or nothing for one cast as a [ritual], and gives the caster's hiding away; the part of the turn is its choice's cost. Darts
 * strike one at a time, after. A saving throw's damage is rolled once, first, then each target saves, one failing it left
 * the spell's rider after the damage; one whose failure
 * afflicts begins the caster's Concentration on it first, ending any it had, and each target saves as [afflicted] says;
 * one whose failure modifies rolls does the same, each target saving as [modified] says; one whose failure gives a form
 * does the same, and its caster then picks the form of each target that failed ([formsFor]). Creatures it strikes are healed, given its
 * ward, or given its bonuses or its mark once the caster has begun to concentrate on it, ending any Concentration it had.
 */
internal fun DndState.cast(
    caster: ActorId,
    spell: Spell.Id,
    chosen: Spell.Level?,
    rulebook: Rulebook,
    dice: Dice,
    free: Boolean = false,
    ritual: Boolean = false,
    aimed: (Int) -> List<DndFrame.Dart.Aimed>,
): SystemResult<DndEvent, DndFrame, DndResume> {
    val casting = actors.getValue(caster)
    val known = checkNotNull(casting.spellOf(KnownAction.Id.Cast(spell))) { "${caster.value} knows no spell $spell" }
    val slot = if (free || ritual) null else casting.slotFor(KnownAction.Id.Cast(spell), chosen)
    val levels = slot?.let(known::levelsAbove) ?: 0
    val aims = aimed(known.targetsAbove(levels).count)
    val paid = if (free) paidFreely(casting, known, rulebook) else paidFor(casting, slot, known, rulebook)
    val source = ActiveEffect.Source.ofSpell(spell, free)
    val chosenTargets = {
        aims.map { aim ->
            when (aim) {
                is DndFrame.Dart.Aimed.At -> aim.target
            }
        }
    }
    return when (val resolves = known.resolves) {
        is Spell.Resolution.Attack -> error("$spell strikes with a spell attack")
        is Spell.Resolution.Save -> when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages -> {
                // One roll of the damage, at the caster's tier, for every creature it strikes, before any of them saves.
                val damage = casting.saveDamageOf(failed, levels)
                val rolled = mapOf(damage.type to damage.amount.roll(casting.numbers(rulebook), dice, times = 1))
                // Each target saves in the state the one before it left.
                val struck = savedInTurn(caster, known.id, rolled, chosenTargets(), rulebook, dice)
                SystemResult(events = paid + struck.events, next = struck.next)
            }
            is Spell.Resolution.Save.OnFail.Afflicts -> {
                val source = ActiveEffect.Source.ofSpell(spell)
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val runsOut = afflictionRunsOut(casting, known, failed)
                val begun = heldBegun(casting, known, source).map { Occurrence.Own(it) }
                spellCast(
                    paid + begun + chosenTargets().flatMap { target ->
                        afflicted(
                            casting, actors.getValue(target), source, resolves.ability, dc, failed, runsOut, rulebook, dice, resolves.advantage,
                        )
                    },
                )
            }
            is Spell.Resolution.Save.OnFail.Picked -> {
                val source = ActiveEffect.Source.ofSpell(spell)
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val begun = heldBegun(casting, known, source).map { Occurrence.Own(it) }
                val thrown = chosenTargets().map { target ->
                    val saving = actors.getValue(target)
                    val stakes = if (failed.options.all { saving.givenOf(it, rulebook).isEmpty() }) Stakes.Harmless else Stakes.Lasting
                    target to saving.rollSave(resolves.ability, dc, this, rulebook, dice, coverAgainst(casting, saving), stakes = stakes, againstSpell = true)
                }
                spellCast(
                    paid + begun + thrown.flatMap { (_, it) -> it.events }.map { Occurrence.Own(it) },
                    asked = thrown.filterNot { (_, it) -> it.saved }.map { (target, _) -> conditionToChoose(casting.id, spell, target, failed) },
                )
            }
            is Spell.Resolution.Save.OnFail.Outlines -> error("$spell outlines the creatures in an area")
            is Spell.Resolution.Save.OnFail.Modifies -> {
                val source = ActiveEffect.Source.ofSpell(spell)
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val runsOut = runsOutAfter(casting, known)
                val begun = concentrationBegun(casting, source).map { Occurrence.Own(it) }
                spellCast(
                    paid + begun + chosenTargets().flatMap { target ->
                        modified(casting, actors.getValue(target), source, resolves.ability, dc, failed, runsOut, rulebook, dice)
                    },
                )
            }
            is Spell.Resolution.Save.OnFail.Commanded -> {
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val thrown = chosenTargets().map { target ->
                    target to actors.getValue(target).rollSave(resolves.ability, dc, this, rulebook, dice, coverAgainst(casting, actors.getValue(target)), againstSpell = true)
                }
                spellCast(
                    paid + thrown.flatMap { (_, it) -> it.events }.map { Occurrence.Own(it) },
                    asked = thrown.filterNot { (_, it) -> it.saved }.map { (target, _) -> commandToChoose(casting.id, spell, target, failed) },
                )
            }
            is Spell.Resolution.Save.OnFail.Polymorphs -> {
                val source = ActiveEffect.Source.ofSpell(spell)
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val begun = concentrationBegun(casting, source).map { Occurrence.Own(it) }
                val thrown = chosenTargets().map { target ->
                    target to actors.getValue(target).rollSave(resolves.ability, dc, this, rulebook, dice, coverAgainst(casting, actors.getValue(target)), againstSpell = true)
                }
                val forms = thrown.filterNot { (_, it) -> it.saved }
                    .map { (target, _) -> target to rulebook.formsFor(actors.getValue(target), failed) }.filter { (_, it) -> it.isNotEmpty() }
                spellCast(
                    paid + begun + thrown.flatMap { (_, it) -> it.events }.map { Occurrence.Own(it) },
                    asked = forms.map { (target, offered) -> formToChoose(casting.id, source, target, offered) },
                )
            }
        }
        is Automatic.Darts -> spellCast(paid + wardedAlready(spell, chosenTargets(), rulebook), wardsOffered(caster, spell, chosenTargets(), rulebook) + aims.map { DndFrame.Dart(caster, spell, it) })
        is Automatic.Gives -> {
            val struck = when (val gift = resolves.gift) {
                is Automatic.Healing -> chosenTargets().flatMap { healedBy(casting, gift, levels, slot, it, rulebook, dice) }
                is Automatic.Ward -> warded(casting, known, gift, chosenTargets())
                is Automatic.Toughness -> chosenTargets().flatMap { toughened(casting, known, gift, slot, it, rulebook) }
                is Automatic.Cure -> chosenTargets().flatMap { target -> curedOf(gift, target) }
                is Automatic.Mark -> marked(casting, source, gift, known, chosenTargets())
                is Automatic.Favor -> favored(casting, source, gift, chosenTargets())
                is Automatic.Bonuses -> blessed(casting, known, gift, chosenTargets())
                is Automatic.Revival -> chosenTargets().flatMap { revivedBy(gift, it) }
                is Automatic.Glows -> glowed(casting, known, source, gift, slot ?: known.level)
                Automatic.Stabilize -> chosenTargets().filter { actors.getValue(it).canBeStabilized }.map(DndEvent::Stabilized)
            }
            val hindering = (resolves.gift as? Automatic.Mark)?.hinders.orEmpty()
            val asked = if (hindering.isEmpty()) emptyList() else chosenTargets().map { hindranceToChoose(caster, source, it, hindering) }
            spellCast(paid + struck.map { Occurrence.Own(it) }, asked = asked)
        }
    }
}

/**
 * What [caster] pays to cast [spell] without a slot besides the part of its turn, which is its choice's cost
 * ([castingCost]): a use of the feature that lets it, its hiding given away, and what a spell cast ends on it.
 */
private fun paidFreely(caster: Actor, spell: Spell, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val pool = checkNotNull(caster.freeCastPool(spell.id)) { "${caster.id.value} casts ${spell.id} with a slot" }
    return (listOf(DndEvent.ResourceSpent(caster.id, Actor.Resource.of(pool.name), 1)) + caster.materialSpent(spell, rulebook) + caster.givenAway() + caster.endedByItsDeeds(Deed.SpellCast))
        .map { Occurrence.Own(it) }
}

/** [caster]'s choice of the command its [spell] gives [target], which failed its save. */
private fun commandToChoose(
    caster: ActorId,
    spell: Spell.Id,
    target: ActorId,
    commanded: Spell.Resolution.Save.OnFail.Commanded,
): Decision<DndFrame, DndResume> {
    val choice = ChooseCommand(caster, spell, target, commanded.commands)
    return Decision("dnd5.5e:option:${target.value}", caster, "Which effect on ${target.value}?", choice.options, choice)
}

/** [caster]'s choice of the condition its [spell] gives [target], which failed its save. */
private fun conditionToChoose(
    caster: ActorId,
    spell: Spell.Id,
    target: ActorId,
    picked: Spell.Resolution.Save.OnFail.Picked,
): Decision<DndFrame, DndResume> {
    val choice = ChooseCondition(caster, spell, target, picked.options.map { it.conditions.single() })
    return Decision("dnd5.5e:option:${target.value}", caster, "Which effect on ${target.value}?", choice.options, choice)
}

/**
 * What [frame]'s condition leaves on its target, which failed its save against the caster's spell: the condition picked,
 * held and ended as the spell's option for it says ([given]), unless the target is immune to it. Refused for a condition
 * the spell does not give, as only a damaged save asks for one.
 */
internal fun DndState.conditionGiven(frame: DndFrame.GiveCondition, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val caster = actors.getValue(frame.caster)
    val known = caster.pickedSpell(frame.spell, rulebook)
    val afflicts = known.picked.of(frame.condition) ?: throw Refusal("${frame.spell} gives no ${frame.condition}")
    // shortcut: a spell an item holds saves at its caster's DC, not the item's; upgrade once an item casts a save spell (scrollsToRead reads only darts).
    val dc = Dc.of(caster.spellSaveDc(frame.spell, rulebook))
    val runsOut = afflictionRunsOut(caster, known.spell, afflicts)
    return given(caster, actors.getValue(frame.target), ActiveEffect.Source.ofSpell(frame.spell), known.ability, dc, afflicts, runsOut, rulebook)
}

/** A spell a creature casts whose failed save gives a condition [picked] from several: the [spell], and the [ability] saved with. */
internal class PickedSpell(val spell: Spell, val ability: Ability, val picked: Spell.Resolution.Save.OnFail.Picked)

/**
 * The spell [this] creature casts by [id], from what it knows or else from an item of the content that holds it, as a
 * Spell Scroll's, or null when neither has it.
 */
// shortcut: the item is any of the content's, not one [this] creature holds, as a scroll read is used up before its darts strike; check what it holds once an item casts a save spell.
internal fun Actor.castingSpell(id: Spell.Id, rulebook: Rulebook): Spell? = spellOf(KnownAction.Id.Cast(id)) ?: rulebook.scrollSpell(id)

/**
 * The spell [this] creature casts by [id] ([castingSpell]) whose failed save gives a condition picked. Refused when it casts
 * no such spell, as only a damaged save names one.
 */
internal fun Actor.pickedSpell(id: Spell.Id, rulebook: Rulebook): PickedSpell {
    val spell = castingSpell(id, rulebook) ?: throw Refusal("${this.id.value} casts no spell $id")
    val save = spell.resolves as? Spell.Resolution.Save ?: throw Refusal("$id is saved against by no one")
    val picked = save.onFail as? Spell.Resolution.Save.OnFail.Picked ?: throw Refusal("$id gives no condition picked")
    return PickedSpell(spell, save.ability, picked)
}

/** [caster]'s choice of which of the [abilities] its mark from [source] hinders on [target]. */
internal fun hindranceToChoose(
    caster: ActorId,
    source: ActiveEffect.Source,
    target: ActorId,
    abilities: List<Ability>,
): Decision<DndFrame, DndResume> {
    val choice = ChooseHindrance(caster, source, target, abilities)
    return Decision("dnd5.5e:option:${target.value}", caster, "Which effect on ${target.value}?", choice.options, choice)
}

/**
 * What [frame]'s hindrance leaves on its target: Disadvantage on its checks with the ability picked, for as long as the
 * caster's mark from the same source lasts on it.
 */
internal fun DndState.hindered(frame: DndFrame.Hinder): List<Occurrence<DndEvent>> {
    val mark = actors.getValue(frame.target).effects.first { it.source == frame.source && it.caster == frame.caster }
    val hindrance = ActiveEffect(
        frame.source, frame.caster, ActiveEffect.What.Changes(Modifier.DisadvantageOnChecksWith(frame.ability)),
        ActiveEffect.Lasts.WhileConcentrating, mark.runsOut,
    )
    return listOf(Occurrence.Own(DndEvent.EffectAdded(frame.target, hindrance)))
}

/**
 * What [frame]'s command leaves on its target: halting, it takes no action or Bonus Action and does not move until its
 * next turn ends; grovelling, it falls Prone first, until it stands, unless it is immune to being Prone, then halts the
 * same way.
 */
internal fun DndState.commanded(frame: DndFrame.GiveCommand, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    val source = ActiveEffect.Source.ofSpell(frame.spell)
    val halted = ActiveEffect(
        source, frame.caster, ActiveEffect.What.Changes(Modifier.Halted), ActiveEffect.Lasts.UntilEnded,
        nextTurnOf(frame.target)?.copy(atItsTurnEnd = true),
    )
    val prone = ActiveEffect(source, frame.caster, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)
    val effects = when (frame.command) {
        Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> listOf(halted)
        Spell.Resolution.Save.OnFail.Commanded.Command.Grovel ->
            listOfNotNull(prone.takeUnless { actors.getValue(frame.target).immuneTo(Condition.Prone, rulebook) }, halted)
    }
    return effects.map { Occurrence.Own(DndEvent.EffectAdded(frame.target, it)) }
}

/**
 * What [caster] pays to cast [spell] besides the part of its turn, which is its choice's cost ([castingCost]): the
 * [slot] and any second slot it spends besides ([slotsSpentOn]), the components it consumes ([materialSpent]), its hiding given away, and what a spell cast ends on it.
 */
private fun DndState.paidFor(caster: Actor, slot: Spell.Level?, spell: Spell, rulebook: Rulebook): List<Occurrence<DndEvent>> =
    (slot?.let { caster.slotsSpentOn(spell, it, this) }.orEmpty() + caster.materialSpent(spell, rulebook) + caster.givenAway() + caster.endedByItsDeeds(Deed.SpellCast)).map { Occurrence.Own(it) }

/**
 * [caster] begins to concentrate on its [spell], ending any Concentration it had, and gives each of the [targets] each
 * of its bonuses, attack rolls first, for as long as it keeps Concentration, at most the spell's minutes.
 */
private fun DndState.blessed(caster: Actor, spell: Spell, bonuses: Automatic.Bonuses, targets: List<ActorId>): List<DndEvent> {
    val source = ActiveEffect.Source.ofSpell(spell.id)
    val runsOut = runsOutAfter(caster, spell)
    return concentrationBegun(caster, source) + targets.flatMap { target ->
        bonuses.bonuses.map { bonus ->
            val effect = ActiveEffect(
                source, caster.id, ActiveEffect.What.Changes(Modifier.Adds(bonus)), ActiveEffect.Lasts.WhileConcentrating,
                runsOut,
            )
            DndEvent.EffectAdded(target, effect)
        }
    }
}

/**
 * [caster] begins to concentrate on its [spell] cast as [source] says, ending any Concentration it had, and marks each
 * of the [targets] with its [mark] from that source for as long as it keeps Concentration, at most the spell's minutes.
 */
private fun DndState.marked(
    caster: Actor,
    source: ActiveEffect.Source,
    mark: Automatic.Mark,
    spell: Spell,
    targets: List<ActorId>,
): List<DndEvent> {
    val runsOut = runsOutAfter(caster, spell)
    return concentrationBegun(caster, source) + targets.map { target ->
        DndEvent.EffectAdded(target, markOf(caster.id, source, mark, runsOut))
    }
}

/**
 * [caster]'s [favor] from [source] on each of the [targets]: their weapon attacks deal its dice more on a hit until the
 * caster's turn comes round as many rounds on as the favor's minutes make, or the fight ends. It needs no Concentration.
 */
private fun DndState.favored(caster: Actor, source: ActiveEffect.Source, favor: Automatic.Favor, targets: List<ActorId>): List<DndEvent> {
    val runsOut = combat?.let { ActiveEffect.RunsOut(caster.id, it.round + ROUNDS_A_MINUTE * favor.minutes) }
    return targets.map { target ->
        val effect = ActiveEffect(
            source, caster.id, ActiveEffect.What.Changes(Modifier.Favored(favor.dice, favor.type)), ActiveEffect.Lasts.UntilEnded,
            runsOut,
        )
        DndEvent.EffectAdded(target, effect)
    }
}

/** What [mark] leaves on a creature [caster] marks from [source], until [runsOut]. */
internal fun markOf(caster: ActorId, source: ActiveEffect.Source, mark: Automatic.Mark, runsOut: ActiveEffect.RunsOut?) =
    ActiveEffect(
        source, caster, ActiveEffect.What.Changes(Modifier.Marked(mark.dice, mark.type)), ActiveEffect.Lasts.WhileConcentrating,
        runsOut,
    )

/**
 * [caster]'s [spell] gives each of the [targets] its [ward]; one held with Concentration first begins it, ending any
 * Concentration the caster had, and lasts at most the spell's minutes.
 */
private fun DndState.warded(caster: Actor, spell: Spell, ward: Automatic.Ward, targets: List<ActorId>): List<DndEvent> =
    when (ward) {
        is Automatic.Ward.HeldArmorClass -> {
            val source = ActiveEffect.Source.ofSpell(spell.id)
            val runsOut = runsOutAfter(caster, spell)
            concentrationBegun(caster, source) + targets.map { DndEvent.EffectAdded(it, wardOf(caster, spell, ward, runsOut)) }
        }
        is Automatic.Ward.BaseArmorClass, is Automatic.Ward.RaisedArmorClass ->
            targets.map { DndEvent.EffectAdded(it, wardOf(caster, spell, ward)) }
    }

/**
 * [target] returns to life with [revival]'s Hit Points, its Death Saving Throws reset and its attunements ended, and
 * with a level of Exhaustion fewer if it died with any.
 */
private fun DndState.revivedBy(revival: Automatic.Revival, target: ActorId): List<DndEvent> =
    listOfNotNull(
        DndEvent.Revived(target, revival.hp),
        DndEvent.ExhaustionChanged(target, -1).takeIf { actors.getValue(target).exhaustion.levels > 0 },
    )

/**
 * The worst of [cure]'s conditions [target] has, ended, one only; nothing when it has none of them. Where that one
 * lasts only while the target has another the cure can end, it ends that other instead, so both go: a cure never frees
 * a creature of what holds it while the condition it holds it with stays. Each effect that ends with the condition
 * ended, from the same source and caster as one of it, ends too. shortcut: the caster does not choose which, the worst
 * (or what it ends with) is ended for every caster; ask the player once a cure's choice frame exists.
 */
private fun DndState.curedOf(cure: Automatic.Cure, target: ActorId): List<DndEvent> {
    val actor = actors.getValue(target)
    val worst = cure.worstOf(actor::has) ?: return emptyList()
    val ended = actor.effects.firstNotNullOfOrNull { effect ->
        effect.endsWith?.takeIf { effect.what == ActiveEffect.What.Has(worst) && it in cure.conditions && actor.has(it) }
    } ?: worst
    val givers = actor.effects.filter { it.what == ActiveEffect.What.Has(ended) }.map { it.source to it.caster }.toSet()
    val tied = actor.effects.filter { it.endsWith == ended && (it.source to it.caster) in givers }.distinct()
    return listOf(DndEvent.ConditionRemoved(target, ended)) + tied.map { DndEvent.EffectRanOut(target, it) }
}

/** [caster] begins to concentrate on the spell that is [source], ending any Concentration it had. */
internal fun concentrationBegun(caster: Actor, source: ActiveEffect.Source): List<DndEvent> =
    listOfNotNull(caster.concentratingOn?.let { DndEvent.ConcentrationEnded(caster.id) }) +
        DndEvent.ConcentrationStarted(caster.id, source)

/**
 * When what [caster]'s [spell] leaves runs out in a fight: as the caster's turn comes round again ten rounds on for each
 * of the spell's minutes. Never outside a fight.
 */
internal fun DndState.runsOutAfter(caster: Actor, spell: Spell): ActiveEffect.RunsOut? {
    val minutes = checkNotNull(spell.concentration) { "${spell.id} is held with no Concentration" }
    val combat = combat ?: return null
    return ActiveEffect.RunsOut(caster.id, combat.round + ROUNDS_A_MINUTE * minutes)
}

/**
 * [frame]'s dart strikes: at the creature it was aimed at, chosen as the spell was cast.
 * The darts strike together, so one at a creature an earlier dart dropped strikes it all the same and its damage past 0
 * Hit Points is lost: nothing is rolled or dealt, and it goes to no other creature; so is one at a creature warded against
 * the spell ([untouchedBy]). Its damage, that of the spell the
 * caster knows or else of the Spell Scroll's it read, is rolled and dealt as any is; with no foe left to find it strikes
 * nothing.
 */
internal fun DndState.dartStruck(frame: DndFrame.Dart, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val caster = actors.getValue(frame.caster)
    val target = when (val aimed = frame.aimed) {
        is DndFrame.Dart.Aimed.At -> actors.getValue(aimed.target).takeUnless { it.isDown || it.untouchedBy(frame.spell, rulebook) }
    } ?: return emptyList()
    val spell = caster.castingSpell(frame.spell, rulebook)
    val damage = checkNotNull(spell?.resolves as? Automatic.Darts) { "${frame.spell} makes no darts" }.damage
    val rolled = damage.amount.roll(caster.numbers(rulebook), dice, times = 1)
    return dealt(target.id, caster.id, mapOf(damage.type to rolled), critical = false, rulebook, dice)
}

/**
 * The spell [id] [this] creature knows whose targets it picks one by one: one cast without an attack roll, a saving
 * throw's at foes or one landing without a roll.
 */
internal fun Actor.picked(id: Spell.Id): Spell {
    val spell = spellOf(KnownAction.Id.Cast(id)) ?: throw Refusal("${this.id.value} knows no spell $id")
    return when (spell.resolves) {
        is Automatic, is Spell.Resolution.Save -> spell
        is Spell.Resolution.Attack -> error("$id strikes with a spell attack")
    }
}

/**
 * Where [frame]'s caster aims its spell's area, the best for it first ([aimsFor]); the decision is told apart by the
 * round and the spell.
 */
internal fun DndState.aimToChoose(frame: DndFrame.AimingArea, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val caster = actors.getValue(frame.actor)
    val area = caster.areaSpell(frame.spell)
    val aims = aimsFor(caster, area.spell, area.area, rulebook).map { AimArea.Aim(it.square, it.caught.map(Actor::id)) }
    val asked = AimArea(frame.actor, frame.spell, frame.slot, aims)
    val key = KnownAction.Id.Cast(frame.spell).key
    return Decision(
        "dnd5.5e:aim:${frame.actor.value}:${combat?.round ?: 0}|$key",
        frame.actor,
        "Where does ${frame.actor.value} aim $key?",
        asked.options,
        asked,
    )
}

/**
 * [frame]'s caster casts its spell with its area aimed at the square, with the slot chosen or else the lowest that will
 * do, and pays as for any spell. One that afflicts begins its Concentration, roughens the ground of a cube of rough
 * ground ([roughGround]), and each creature the area catches, as it does for one that outlines,
 * ([caughtBy]), in the Initiative order, saves against the caster's spell save DC as [afflicted] says. One that deals
 * damage rolls it once, first, then each creature caught saves against it in turn ([savedAgainst]), each where those
 * before it were left, and what any of them is still to do, as a flight, runs after them all, each chosen once
 * those before it are done.
 */
internal fun DndState.castInArea(frame: DndFrame.CastInArea, rulebook: Rulebook, dice: Dice): Stepped {
    val caster = actors.getValue(frame.actor)
    val area = caster.areaSpell(frame.spell)
    val slot = caster.slotFor(KnownAction.Id.Cast(frame.spell), frame.slot)
    val paid = paidFor(caster, slot, area.spell, rulebook)
    val caught = caughtBy(caster, area.spell, area.area, frame.square, rulebook)
    return when (val failed = area.onFail) {
        is Spell.Resolution.Save.OnFail.Afflicts -> {
            val source = ActiveEffect.Source.ofSpell(frame.spell)
            val dc = Dc.of(caster.spellSaveDc(frame.spell, rulebook))
            val runsOut = afflictionRunsOut(caster, area.spell, failed)
            val roughened = roughGround(caster, source, area.area, frame.square, runsOut)
            SystemResult(
                events = paid + (heldBegun(caster, area.spell, source) + roughened).map { Occurrence.Own(it) } + caught.flatMap { creature ->
                    afflicted(caster, creature, source, area.ability, dc, failed, runsOut, rulebook, dice)
                },
            )
        }
        is Spell.Resolution.Save.OnFail.Damages -> {
            val damage = caster.saveDamageOf(failed, slot?.let(area.spell::levelsAbove) ?: 0)
            val rolled = mapOf(damage.type to damage.amount.roll(caster.numbers(rulebook), dice, times = 1))
            // Each creature caught saves in the state the one before it left.
            val struck = savedInTurn(caster.id, frame.spell, rolled, caught.map { it.id }, rulebook, dice)
            SystemResult(events = paid + struck.events, next = struck.next)
        }
        is Spell.Resolution.Save.OnFail.Outlines -> {
            val source = ActiveEffect.Source.ofSpell(frame.spell)
            val dc = Dc.of(caster.spellSaveDc(frame.spell, rulebook))
            val left = outlineOf(caster, source, failed, slot ?: area.spell.level, runsOutAfter(caster, area.spell))
            SystemResult(
                events = paid + concentrationBegun(caster, source).map { Occurrence.Own(it) } +
                    caught.flatMap { outlined(caster, it, area.ability, dc, left, rulebook, dice) },
            )
        }
        is Spell.Resolution.Save.OnFail.Commanded -> error("${frame.spell} commands one foe")
        is Spell.Resolution.Save.OnFail.Modifies -> error("${frame.spell} modifies the rolls of foes chosen")
        is Spell.Resolution.Save.OnFail.Picked -> error("${frame.spell} gives a condition picked to foes chosen")
        is Spell.Resolution.Save.OnFail.Polymorphs -> error("${frame.spell} gives one foe a form")
    }
}

/**
 * The ground a cube of rough ground aimed at [square] makes Difficult Terrain, left on [caster] from [source] while it
 * keeps Concentration, at most until it [runsOut]; nothing for any other area.
 */
private fun roughGround(
    caster: Actor,
    source: ActiveEffect.Source,
    area: Spell.Resolution.Save.Area,
    square: Square,
    runsOut: ActiveEffect.RunsOut?,
): List<DndEvent> = when (area) {
    is Spell.Resolution.Save.RoughCube -> {
        val ground = ActiveEffect(
            source, caster.id, ActiveEffect.What.Changes(Modifier.RoughGround(square, area.side)), ActiveEffect.Lasts.WhileConcentrating,
            runsOut,
        )
        listOf(DndEvent.EffectAdded(caster.id, ground))
    }
    is Spell.Resolution.Save.Sphere, is Spell.Resolution.Save.Cube, is Spell.Resolution.Save.PlacedCube -> emptyList()
}

/**
 * [target]'s save of [ability] against [caster]'s spell, [source], at [dc], made without a roll and succeeding where
 * the affliction spares it ([sparedBy]): a failure leaves each of the conditions it
 * [afflicts] with that the target is given ([givenOf]), in the order the spell gives them, while the caster keeps Concentration, at most until it [runsOut],
 * each saved against again at the end of the target's turns, or, where the target breaks free of them, escaped with
 * its check against the same DC. One that ends with another of them is given with its tie. The save has [advantage]
 * where the spell gives a creature it is cast on in a fight that.
 */
private fun DndState.afflicted(
    caster: Actor,
    target: Actor,
    source: ActiveEffect.Source,
    ability: Ability,
    dc: Dc,
    afflicts: Spell.Resolution.Save.OnFail.Afflicts,
    runsOut: ActiveEffect.RunsOut?,
    rulebook: Rulebook,
    dice: Dice,
    advantage: Boolean = false,
): List<Occurrence<DndEvent>> {
    if (target.sparedBy(afflicts, rulebook)) return emptyList()
    val stakes = if (target.givenOf(afflicts, rulebook).isEmpty()) Stakes.Harmless else Stakes.Lasting
    val thrown = target.rollSave(ability, dc, this, rulebook, dice, coverAgainst(caster, target), advantage, stakes, againstSpell = true)
    val saved = thrown.events.map { Occurrence.Own(it) }
    if (thrown.saved) return saved
    return saved + given(caster, target, source, ability, dc, afflicts, runsOut, rulebook)
}

/**
 * What [afflicts] leaves on [target] once it fails its save of [ability] against [caster]'s spell, [source], at [dc]:
 * each of its conditions the target is given ([givenOf]), in the order the spell gives them, while the caster keeps
 * Concentration or, for an affliction of so many minutes, until ended, at most until it [runsOut], each saved against
 * again at the end of the target's turns where it saves again, or, where the target breaks free of them, escaped with
 * its check against the same DC. One that ends with another of them is given with its tie.
 *
 * shortcut: a charm of an hour or a day (Charm Person, Charm Monster, Animal Friendship) ends with its fight (weaker),
 * upgrade when a spell's condition lingers past a fight as a stat block's does. That the charmed creature is Friendly is
 * not played (weaker), upgrade when a creature's attitude to the party is kept.
 */
private fun given(
    caster: Actor,
    target: Actor,
    source: ActiveEffect.Source,
    ability: Ability,
    dc: Dc,
    afflicts: Spell.Resolution.Save.OnFail.Afflicts,
    runsOut: ActiveEffect.RunsOut?,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val escape = afflicts.breaksFree?.let { ActiveEffect.Escape(it, dc) }
    val repeated = ActiveEffect.RepeatedSave(ability, dc, afflicts.worse).takeIf { escape == null && afflicts.savesAgain }
    val lasts = if (afflicts.minutes == null) ActiveEffect.Lasts.WhileConcentrating else ActiveEffect.Lasts.UntilEnded
    return target.givenOf(afflicts, rulebook).map { condition ->
        val effect = ActiveEffect(
            source, caster.id, ActiveEffect.What.Has(condition), lasts, runsOut,
            endsOnDamage = afflicts.endsOnDamage, shaken = afflicts.shaken, repeats = repeated,
            savesOnDamage = afflicts.savesOnDamage, escape = escape, endsWith = afflicts.endsWith[condition],
            endsOnCasterSideDamage = afflicts.endsOnCasterSideDamage,
        )
        Occurrence.Own(DndEvent.EffectAdded(target.id, effect))
    }
}

/** [caster]'s Concentration on [spell], cast as [source] says, begun, ending any it had; nothing for a spell held without it. */
private fun heldBegun(caster: Actor, spell: Spell, source: ActiveEffect.Source): List<DndEvent> =
    if (spell.concentration == null) emptyList() else concentrationBegun(caster, source)

/**
 * When what [afflicts] leaves from [caster]'s [spell] runs out in a fight: after the spell's minutes of Concentration
 * ([runsOutAfter]), or after the affliction's own minutes where it is held without it. Never outside a fight.
 */
private fun DndState.afflictionRunsOut(caster: Actor, spell: Spell, afflicts: Spell.Resolution.Save.OnFail.Afflicts): ActiveEffect.RunsOut? {
    val minutes = afflicts.minutes ?: return runsOutAfter(caster, spell)
    val combat = combat ?: return null
    return ActiveEffect.RunsOut(caster.id, combat.round + ROUNDS_A_MINUTE * minutes)
}

/**
 * [target]'s save of [ability] against [caster]'s spell, [source], at [dc]: a failure leaves each of the bonuses it
 * [modifies] rolls with on the target, in the order the spell gives them, while the caster keeps Concentration, at most
 * until it [runsOut]; a success leaves nothing.
 */
private fun DndState.modified(
    caster: Actor,
    target: Actor,
    source: ActiveEffect.Source,
    ability: Ability,
    dc: Dc,
    modifies: Spell.Resolution.Save.OnFail.Modifies,
    runsOut: ActiveEffect.RunsOut?,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val thrown = target.rollSave(ability, dc, this, rulebook, dice, coverAgainst(caster, target))
    val saved = thrown.events.map { Occurrence.Own(it) }
    if (thrown.saved) return saved
    return saved + modifies.bonuses.map { bonus ->
        val effect = ActiveEffect(source, caster.id, ActiveEffect.What.Changes(Modifier.Adds(bonus)), ActiveEffect.Lasts.WhileConcentrating, runsOut)
        Occurrence.Own(DndEvent.EffectAdded(target.id, effect))
    }
}

/**
 * What [outlines], cast by [caster] at [level] as [source] says, leaves on each creature that fails its save, while the
 * caster keeps Concentration, at most until it [runsOut]: its outline, and the light it sheds from wherever it stands.
 * shortcut: objects are not outlined and shed no light (weaker), upgrade when an object bears an effect.
 */
private fun outlineOf(
    caster: Actor,
    source: ActiveEffect.Source,
    outlines: Spell.Resolution.Save.OnFail.Outlines,
    level: Spell.Level,
    runsOut: ActiveEffect.RunsOut?,
): List<ActiveEffect> = listOf(Modifier.Outlined, Modifier.Lit(outlines.sheds, at = null, level)).map {
    ActiveEffect(source, caster.id, ActiveEffect.What.Changes(it), ActiveEffect.Lasts.WhileConcentrating, runsOut)
}

/** [target]'s save of [ability] against [caster]'s spell at [dc]: a failure leaves each of the effects [left] on it, a success nothing. */
private fun DndState.outlined(
    caster: Actor,
    target: Actor,
    ability: Ability,
    dc: Dc,
    left: List<ActiveEffect>,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val thrown = target.rollSave(ability, dc, this, rulebook, dice, coverAgainst(caster, target), againstSpell = true)
    val given = if (thrown.saved) emptyList() else left.map { DndEvent.EffectAdded(target.id, it) }
    return (thrown.events + given).map { Occurrence.Own(it) }
}

/** A spell aimed at an [area]: the [spell], the [ability] its targets save with, and what a failed save does ([onFail]). */
internal class AreaSpell(
    val spell: Spell,
    val ability: Ability,
    val area: Spell.Resolution.Save.Area,
    val onFail: Spell.Resolution.Save.OnFail,
)

/** The spell [this] creature knows by [id] that is aimed at an area. */
internal fun Actor.areaSpell(id: Spell.Id): AreaSpell {
    val spell = spellOf(KnownAction.Id.Cast(id)) ?: throw Refusal("${this.id.value} knows no spell $id")
    val save = when (val resolves = spell.resolves) {
        is Spell.Resolution.Save -> resolves
        is Spell.Resolution.Attack, is Automatic -> error("$id is saved against by no area")
    }
    return AreaSpell(spell, save.ability, checkNotNull(save.area) { "$id strikes one foe" }, save.onFail)
}

internal const val ROUNDS_A_MINUTE = 10
