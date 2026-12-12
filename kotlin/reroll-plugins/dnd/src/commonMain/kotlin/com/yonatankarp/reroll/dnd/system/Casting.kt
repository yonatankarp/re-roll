package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.feetBetween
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
 * The spells [this] creature can choose to cast on its turn: first those a feature lets it cast without a slot
 * ([freeCastChoices]), then each in the order known, a spell attack as offered among the [attacks], and a spell cast
 * without an attack roll as [castChoices] offers it.
 */
internal fun Actor.spellChoices(attacks: List<TurnChoice.Use>, state: DndState, rulebook: Rulebook): List<TurnChoice> =
    spells(rulebook).flatMap { freeCastChoices(it, state, rulebook) } + spells(rulebook).flatMap { spell ->
        when (spell.resolves) {
            is Spell.Resolution.Attack -> attacks.filter { it.action == KnownAction.Id.Cast(spell.id) }
            is Spell.Resolution.Save -> if (spell.resolves.area != null) areaChoices(spell, state, rulebook) else castChoices(spell, state, rulebook)
            is Automatic -> castChoices(spell, state, rulebook)
        }
    }

/**
 * Casting [spell], whose area is aimed at a square next, while the part of the turn it spends and a slot are left and
 * a foe is in reach.
 */
private fun Actor.areaChoices(spell: Spell, state: DndState, rulebook: Rulebook): List<TurnChoice.Cast> =
    if (canCastNow(spell) && state.inReachOf(this, spell, Spell.Side.Foes, rulebook).isNotEmpty()) {
        listOf(TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.Area))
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

/** The creatures [caster]'s [spell] can strike on [side], within its range ([inReach]). */
internal fun DndState.inReachOf(caster: Actor, spell: Spell, side: Spell.Side, rulebook: Rulebook): List<Actor> =
    inReach(caster, spell.range, side, rulebook)

/**
 * The creatures [caster] can strike on [side] within [feet], in the Initiative order, not behind Total Cover: foes still
 * standing that don't have it Charmed and that its side knows of, or its own side, itself and the dying included, but
 * not the dead.
 */
internal fun DndState.inReach(caster: Actor, feet: Int, side: Spell.Side, rulebook: Rulebook): List<Actor> {
    val charmers = caster.effects.filter { it.what == ActiveEffect.What.Has(Condition.Charmed) }.map { it.caster }.toSet()
    val known = knownBy(caster.side, rulebook)
    return combat?.order.orEmpty().map(actors::getValue)
        .filter {
            when (side) {
                Spell.Side.Foes -> it.side != caster.side && !it.isDown && it.id !in charmers && known(it)
                Spell.Side.Allies -> it.side == caster.side && !it.isDead
            }
        }
        .filter { feetBetween(caster, it) <= feet && coverAgainst(caster, it) != Cover.Total }
}

/**
 * Who [frame]'s caster adds to or takes back from those its spell strikes, among the creatures in reach now; the
 * decision is told apart by the round, the spell, how many it strikes and those picked.
 */
internal fun DndState.targetsToPick(frame: DndFrame.ChooseTargets, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val caster = actors.getValue(frame.actor)
    val (spell, automatic) = caster.automatic(frame.spell)
    val targets = automatic.targetsAbove((frame.slot ?: caster.slotToSpend(spell))?.let(spell::levelsAbove) ?: 0)
    val darts = when (targets) {
        is Spell.Targets.Darts -> true
        is Spell.Targets.Creatures -> false
    }
    val candidates = inReachOf(caster, spell, automatic.side, rulebook).map { PickTargets.Candidate(it.id, it.hp) }
    return pickDecision(PickTargets(frame.actor, Picking.OfSpell(frame.spell, frame.slot), candidates, targets.count, darts, frame.picked))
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
 * What casting a spell without an attack roll does: what happens now, the darts still to strike, and the commands its
 * caster is asked to pick for the creatures that failed their saves.
 */
internal class SpellCast(
    val events: List<Occurrence<DndEvent>>,
    val darts: List<DndFrame.Dart>,
    val commands: List<Decision<DndFrame, DndResume>> = emptyList(),
)

/**
 * [caster] casts its [spell], cast without an attack roll, with the [chosen] slot or else the lowest that will do,
 * where [aimed] puts as many darts or creatures as it then has. It spends the part of the turn its casting time
 * spends, then the slot, and gives the caster's hiding away. Darts strike one at a time, after. A saving throw's
 * damage is rolled once, first, then each target saves; one whose failure afflicts begins the caster's Concentration on
 * it first, ending any it had, and each target saves as [afflicted] says. Creatures it strikes are healed, given its
 * ward, or given its bonuses or its mark once the caster has begun to concentrate on it, ending any Concentration it had.
 */
internal fun DndState.cast(
    caster: ActorId,
    spell: Spell.Id,
    chosen: Spell.Level?,
    rulebook: Rulebook,
    dice: Dice,
    free: Boolean = false,
    aimed: (Int) -> List<DndFrame.Dart.Aimed>,
): SpellCast {
    val casting = actors.getValue(caster)
    val known = checkNotNull(casting.spellOf(KnownAction.Id.Cast(spell))) { "${caster.value} knows no spell $spell" }
    val slot = if (free) null else casting.slotFor(KnownAction.Id.Cast(spell), chosen)
    val levels = slot?.let(known::levelsAbove) ?: 0
    val aims = aimed(known.targetsAbove(levels).count)
    val paid = if (free) paidFreely(casting, known) else paidFor(casting, known, slot)
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell).key + if (free) FREE_CAST else "")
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
        is Spell.Resolution.Save -> when (val failed = resolves.onFail) {
            is Spell.Resolution.Save.OnFail.Damages -> {
                // One roll of the damage, at the caster's tier, for every creature it strikes, before any of them saves.
                val damage = casting.saveDamageOf(known)
                val rolled = mapOf(damage.type to damage.amount.roll(casting.numbers(rulebook), dice, times = 1))
                val onSuccess = casting.savedDamageOf(known)
                SpellCast(
                    paid + chosenTargets().flatMap { savedAgainst(casting, resolves.ability, rolled, onSuccess, it, rulebook, dice, known.id) },
                    emptyList(),
                )
            }
            is Spell.Resolution.Save.OnFail.Afflicts -> {
                val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell).key)
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val runsOut = runsOutAfter(casting, known)
                val begun = concentrationBegun(casting, source).map { Occurrence.Own(it) }
                SpellCast(
                    paid + begun + chosenTargets().flatMap { target ->
                        afflicted(casting, actors.getValue(target), source, resolves.ability, dc, failed, runsOut, rulebook, dice)
                    },
                    emptyList(),
                )
            }
            is Spell.Resolution.Save.OnFail.Commanded -> {
                val dc = Dc.of(casting.spellSaveDc(spell, rulebook))
                val thrown = chosenTargets().map { target ->
                    target to actors.getValue(target).rollSave(resolves.ability, dc, rulebook, dice, coverAgainst(casting, actors.getValue(target)))
                }
                SpellCast(
                    paid + thrown.mapNotNull { (_, it) -> it.rolled }.map { Occurrence.Own(it) },
                    emptyList(),
                    thrown.filterNot { (_, it) -> it.saved }.map { (target, _) -> commandToChoose(casting.id, spell, target, failed) },
                )
            }
        }
        is Automatic -> when (resolves.targets) {
            is Spell.Targets.Darts ->
                SpellCast(paid, aims.map { DndFrame.Dart(caster, spell, it) })
            is Spell.Targets.Creatures -> {
                val healing = resolves.healing
                val ward = resolves.ward
                val toughness = resolves.toughness
                val cure = resolves.cure
                val mark = resolves.mark
                val struck = when {
                    healing != null -> chosenTargets().flatMap { healedBy(casting, healing, levels, slot, it, rulebook, dice) }
                    ward != null -> warded(casting, known, ward, chosenTargets())
                    toughness != null -> chosenTargets().flatMap { toughened(casting, known, toughness, slot, it, rulebook) }
                    cure != null -> chosenTargets().mapNotNull { target -> curedOf(cure, target) }
                    mark != null -> marked(casting, source, mark, known, chosenTargets())
                    else -> blessed(casting, known, resolves, chosenTargets())
                }
                SpellCast(paid + struck.map { Occurrence.Own(it) }, emptyList())
            }
        }
    }
}

/**
 * What [caster] pays to cast [spell] without a slot: the part of its turn the spell spends, a use of the feature that
 * lets it, and its hiding given away.
 */
private fun paidFreely(caster: Actor, spell: Spell): List<Occurrence<DndEvent>> {
    val pool = checkNotNull(caster.freeCastPool(spell.id)) { "${caster.id.value} casts ${spell.id} with a slot" }
    return (
        listOf(DndEvent.BudgetSpent(caster.id, spell.castingTime.part), DndEvent.ResourceSpent(caster.id, Actor.Resource.of(pool.name), 1)) +
            caster.givenAway()
        ).map { Occurrence.Own(it) }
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

/**
 * What [frame]'s command leaves on its target: halting, it takes no action or Bonus Action and does not move until its
 * next turn ends; grovelling, it falls Prone first, until it stands, then halts the same way.
 */
internal fun DndState.commanded(frame: DndFrame.GiveCommand): List<Occurrence<DndEvent>> {
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(frame.spell).key)
    val halted = ActiveEffect(
        source, frame.caster, ActiveEffect.What.Changes(Modifier.Halted), ActiveEffect.Lasts.UntilEnded,
        nextTurnOf(frame.target)?.copy(atItsTurnEnd = true),
    )
    val prone = ActiveEffect(source, frame.caster, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded)
    val effects = when (frame.command) {
        Spell.Resolution.Save.OnFail.Commanded.Command.Halt -> listOf(halted)
        Spell.Resolution.Save.OnFail.Commanded.Command.Grovel -> listOf(prone, halted)
    }
    return effects.map { Occurrence.Own(DndEvent.EffectAdded(frame.target, it)) }
}

/** What [caster] pays to cast [spell]: the part of its turn the spell spends, the [slot], and its hiding given away. */
private fun DndState.paidFor(caster: Actor, spell: Spell, slot: Spell.Level?): List<Occurrence<DndEvent>> = (
    listOf(DndEvent.BudgetSpent(caster.id, spell.castingTime.part)) +
        slot?.let { caster.slotSpent(it, this) }.orEmpty() + caster.givenAway()
    ).map { Occurrence.Own(it) }

/**
 * [caster] begins to concentrate on its [spell], ending any Concentration it had, and gives each of the [targets] each
 * of its bonuses, attack rolls first, for as long as it keeps Concentration, at most the spell's minutes.
 */
private fun DndState.blessed(caster: Actor, spell: Spell, automatic: Automatic, targets: List<ActorId>): List<DndEvent> {
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell.id).key)
    val runsOut = runsOutAfter(caster, spell)
    return concentrationBegun(caster, source) + targets.flatMap { target ->
        automatic.bonuses.map { bonus ->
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

/** What [mark] leaves on a creature [caster] marks from [source], until [runsOut]. */
private fun markOf(caster: ActorId, source: ActiveEffect.Source, mark: Automatic.Mark, runsOut: ActiveEffect.RunsOut?) =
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
            val source = ActiveEffect.Source.of(KnownAction.Id.Cast(spell.id).key)
            val runsOut = runsOutAfter(caster, spell)
            concentrationBegun(caster, source) + targets.map { DndEvent.EffectAdded(it, wardOf(caster, spell, ward, runsOut)) }
        }
        is Automatic.Ward.BaseArmorClass, is Automatic.Ward.RaisedArmorClass ->
            targets.map { DndEvent.EffectAdded(it, wardOf(caster, spell, ward)) }
    }

/** The worst of [cure]'s conditions [target] has, ended; nothing when it has none of them. */
private fun DndState.curedOf(cure: Automatic.Cure, target: ActorId): DndEvent? =
    cure.worstOf(actors.getValue(target)::has)?.let { DndEvent.ConditionRemoved(target, it) }

/** [caster] begins to concentrate on the spell that is [source], ending any Concentration it had. */
private fun concentrationBegun(caster: Actor, source: ActiveEffect.Source): List<DndEvent> =
    listOfNotNull(caster.concentratingOn?.let { DndEvent.ConcentrationEnded(caster.id) }) +
        DndEvent.ConcentrationStarted(caster.id, source)

/**
 * When what [caster]'s [spell] leaves runs out in a fight: as the caster's turn comes round again ten rounds on for each
 * of the spell's minutes. Never outside a fight.
 */
private fun DndState.runsOutAfter(caster: Actor, spell: Spell): ActiveEffect.RunsOut? {
    val minutes = checkNotNull(spell.concentration) { "${spell.id} is held with no Concentration" }
    val combat = combat ?: return null
    return ActiveEffect.RunsOut(caster.id, combat.round + ROUNDS_A_MINUTE * minutes)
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
    return dealt(target.id, mapOf(damage.type to rolled), critical = false, rulebook, dice)
}

/** The spell [this] creature knows by [id], which strikes without a roll, and how. */
internal fun Actor.automatic(id: Spell.Id): Pair<Spell, Automatic> {
    val spell = checkNotNull(spellOf(KnownAction.Id.Cast(id))) { "${this.id.value} knows no spell $id" }
    return when (val resolves = spell.resolves) {
        is Automatic -> spell to resolves
        is Spell.Resolution.Attack, is Spell.Resolution.Save -> error("$id strikes with a roll")
    }
}

/**
 * Where [frame]'s caster aims its spell's area: each square in range, the squares catching the most standing foes it
 * knows of first; the decision is told apart by the round and the spell.
 */
internal fun DndState.aimToChoose(frame: DndFrame.AimingArea, rulebook: Rulebook): Decision<DndFrame, DndResume> {
    val caster = actors.getValue(frame.actor)
    val area = caster.areaSpell(frame.spell)
    val aims = aimsFor(caster, area.spell, area.sphere, rulebook).map { AimArea.Aim(it.square, it.caught.map(Actor::id)) }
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
 * [frame]'s caster casts its spell with its area aimed at the square: it pays as for any spell, begins to concentrate
 * on it, and each foe the area catches, in the Initiative order, saves against the caster's spell save DC, as
 * [afflicted] says.
 */
internal fun DndState.castInArea(frame: DndFrame.CastInArea, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val caster = actors.getValue(frame.actor)
    val area = caster.areaSpell(frame.spell)
    val slot = caster.slotFor(KnownAction.Id.Cast(frame.spell), frame.slot)
    val source = ActiveEffect.Source.of(KnownAction.Id.Cast(frame.spell).key)
    val begun = paidFor(caster, area.spell, slot) + concentrationBegun(caster, source).map { Occurrence.Own(it) }
    val dc = Dc.of(caster.spellSaveDc(frame.spell, rulebook))
    val runsOut = runsOutAfter(caster, area.spell)
    return begun + caughtBy(caster, area.sphere, frame.square).flatMap { foe ->
        afflicted(caster, foe, source, area.ability, dc, area.afflicts, runsOut, rulebook, dice)
    }
}

/**
 * [target]'s save of [ability] against [caster]'s spell, [source], at [dc]: a failure leaves each of the conditions it
 * [afflicts] with, in the order the spell gives them, while the caster keeps Concentration, at most until it [runsOut],
 * each saved against again at the end of the target's turns.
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
): List<Occurrence<DndEvent>> {
    val thrown = target.rollSave(ability, dc, rulebook, dice, coverAgainst(caster, target))
    val saved = listOfNotNull(thrown.rolled).map { Occurrence.Own(it) }
    if (thrown.saved) return saved
    val repeated = ActiveEffect.RepeatedSave(ability, dc, afflicts.worse)
    return saved + afflicts.conditions.map { condition ->
        val effect = ActiveEffect(
            source, caster.id, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.WhileConcentrating, runsOut,
            endsOnDamage = afflicts.endsOnDamage, shaken = afflicts.shaken, repeats = repeated,
            savesOnDamage = afflicts.savesOnDamage,
        )
        Occurrence.Own(DndEvent.EffectAdded(target.id, effect))
    }
}

/** A spell aimed at an area: the [spell], the [ability] its targets save with, its [sphere], and what a failed save [afflicts]. */
internal class AreaSpell(
    val spell: Spell,
    val ability: Ability,
    val sphere: Spell.Resolution.Save.Sphere,
    val afflicts: Spell.Resolution.Save.OnFail.Afflicts,
)

/** The spell [this] creature knows by [id] that is aimed at an area. */
internal fun Actor.areaSpell(id: Spell.Id): AreaSpell {
    val spell = checkNotNull(spellOf(KnownAction.Id.Cast(id))) { "${this.id.value} knows no spell $id" }
    val save = when (val resolves = spell.resolves) {
        is Spell.Resolution.Save -> resolves
        is Spell.Resolution.Attack, is Automatic -> error("$id is saved against by no area")
    }
    val sphere = checkNotNull(save.area) { "$id strikes one foe" }
    return when (val failed = save.onFail) {
        is Spell.Resolution.Save.OnFail.Afflicts -> AreaSpell(spell, save.ability, sphere, failed)
        is Spell.Resolution.Save.OnFail.Damages, is Spell.Resolution.Save.OnFail.Commanded -> error("$id strikes one foe")
    }
}

internal const val ROUNDS_A_MINUTE = 10
