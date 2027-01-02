package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.SaveEdge
import com.yonatankarp.reroll.dnd.damage.Damage
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Cover
import com.yonatankarp.reroll.dnd.sight.coverAgainst
import com.yonatankarp.reroll.dnd.sight.squareOf
import com.yonatankarp.reroll.dnd.spellcasting.CantripTier
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult
import kotlin.math.sqrt

/**
 * The damage a failed save against [this] caster's spell that [damages] takes: at the caster's tier for a cantrip, and
 * for a levelled spell cast [levelsAbove] its own level with the dice each level adds.
 */
fun Actor.saveDamageOf(damages: Spell.Resolution.Save.OnFail.Damages, levelsAbove: Int = 0): Damage =
    if (damages.upcast != null) {
        damages.damageWith(levelsAbove)
    } else {
        damages.damageAt(CantripTier.at(checkNotNull(build) { "${id.value} casts no spell" }.level))
    }

/**
 * [target]'s saving throw of [ability] against [dc], [caster]'s spell save DC unless a stat block prints another (for its [spell], when a spell forces it), a Dexterity save with what its cover from the
 * caster adds, against damage already [rolled]: a failure takes all of it, and a success what [onSuccess] leaves of
 * each, each dealt as a hit's damage is, and a failure what the spell's [rider] leaves on it besides, after the damage,
 * with what is still to happen of it to run next: first the save to keep Concentration where the damage hurt a creature
 * concentrating. A Dexterity save of damage halved on a success takes what Evasion leaves ([evaded]). The save has
 * Advantage where [advantage] says, as a Luck Point spent on it gives. A failure also leaves [onAFailure], as the
 * conditions a stat block's save gives, and a rolled failure by a margin or more what [onAFailureBy] holds for it, and
 * a success [onASuccess], as the immunity it leaves, after the damage. The save forced on a foe extends what the caster
 * keeps up turn by turn. A save of an area centred elsewhere takes the [cover] it has from there in place of its cover
 * from the caster, and Magic Resistance counts where it is [againstSpell]. The save goes worse for the creatures its
 * [edges] name, and a failure of one that [drains] lowers the target's Hit Point maximum by the damage it took, left by
 * that source ([maxHpLowered]).
 */
internal fun DndState.savedAgainst(
    caster: Actor,
    ability: Ability,
    rolled: Map<DamageType, Int>,
    onSuccess: SavedDamage,
    target: ActorId,
    rulebook: Rulebook,
    dice: Dice,
    spell: Spell.Id? = null,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider? = null,
    dc: Dc = Dc.of(caster.spellSaveDc(spell, rulebook)),
    advantage: Boolean = false,
    onAFailure: List<DndEvent> = emptyList(),
    onASuccess: List<DndEvent> = emptyList(),
    cover: Cover? = null,
    againstSpell: Boolean = spell != null,
    onAFailureBy: Map<Int, List<DndEvent>> = emptyMap(),
    edges: List<SaveEdge> = emptyList(),
    drains: ActiveEffect.Source? = null,
): Stepped {
    val saving = actors.getValue(target)
    val halves = onSuccess == SavedDamage.Half

    // What each damage type deals on a success or a failure, with what Evasion leaves.
    fun takenOn(saved: Boolean) = rolled.mapValues { (_, amount) ->
        saving.evaded(ability, halves, saved, amount) ?: if (saved) onSuccess.kept(amount) else amount
    }
    // A failure that leaves a rider puts something lasting at stake; one with none, the damage alone.
    val stakes = if ((spell != null && rider != null) || onAFailure.isNotEmpty() || onAFailureBy.isNotEmpty() || drains != null) {
        Stakes.Lasting
    } else {
        Stakes.Damage(failure = takenOn(false), success = takenOn(true))
    }
    val thrown = saving.rollSave(ability, dc, this, rulebook, dice, cover ?: coverAgainst(caster, saving), advantage, stakes, againstSpell, edges)
    val reported = (thrown.events + extendedBy(caster.id, target)).map { Occurrence.Own(it) }
    // The damage is dealt with the use spent, so a save it gives again counts it.
    val resisted = thrown.spent?.let { afterOwn(listOf(Occurrence.Own(it))) } ?: this
    val damaged = reported + resisted.dealt(target, caster.id, takenOn(thrown.saved), critical = false, rulebook, dice)
    val ridden = spell?.takeIf { !thrown.saved }?.let { riderOnAFailure(caster, it, rider, target, ActiveEffect.RepeatedSave(ability, dc), rulebook) } ?: SystemResult()
    // A failure with no roll (a helpless creature's) fails by no margin, so it gives nothing a margin does (weaker).
    val margin = thrown.rolled?.takeUnless { thrown.saved }?.let { dc.value - it.total }
    val byMargin = onAFailureBy.filterKeys { margin != null && margin >= it }.values.flatten()
    val left = SystemResult(events = (if (thrown.saved) onASuccess else onAFailure + byMargin).map { Occurrence.Own(it) } + ridden.events, next = ridden.next)
    val drain = drains ?: spell?.takeIf { rider == Spell.Resolution.Save.OnFail.Damages.Rider.LowersItsMaxHp }?.let { ActiveEffect.Source.ofSpell(it) }
    val drained = drain?.takeIf { !thrown.saved }
        ?.let { afterOwn(damaged).maxHpLowered(target, damaged.takenBy(target), it, caster.id, rulebook) }.orEmpty().map { Occurrence.Own(it) }
    // Keeping Concentration through the damage comes before what the spell leaves on a failure.
    val kept = listOfNotNull(concentrationTested(target, damaged.takenBy(target))).map { Next.Run(it) }
    return SystemResult(events = damaged + drained + left.events, next = kept + left.next)
}

/**
 * What [caster]'s [spell] leaves on [target] when it fails its save, besides the damage it took: its [rider].
 * Disadvantage on its next attack lasts until the end of the target's next turn; a push moves it straight away
 * from the caster, if it is no larger than the spell pushes, as far as walls, the map's edge and other living creatures let it, whether or not the damage dropped
 * it. Fleeing is the target's own move with its Reaction, run next ([fledFrom]), so that it is chosen once the damage
 * is dealt and any creature that fled before it has moved. Damage at the end of its turn waits for its next turn, the
 * one after this where it fails on its own, and a condition lasts its minutes, ended by the save made [again], for a creature not immune to it. A
 * maximum lowered is the damage's own ([maxHpLowered]). Nothing for a spell without one.
 */
private fun DndState.riderOnAFailure(
    caster: Actor,
    spell: Spell.Id,
    rider: Spell.Resolution.Save.OnFail.Damages.Rider?,
    target: ActorId,
    again: ActiveEffect.RepeatedSave,
    rulebook: Rulebook,
): Stepped = when (rider) {
    Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack -> owned(
        listOf(
            DndEvent.EffectAdded(
                target,
                ActiveEffect(
                    ActiveEffect.Source.ofSpell(spell), caster.id, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
                    ActiveEffect.Lasts.UntilEnded, nextTurnOf(target)?.copy(atItsTurnEnd = true),
                ),
            ),
        ),
    )
    is Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway -> {
        val pushed = actors.getValue(target).takeIf { rider.largest == null || it.noLargerThan(rider.largest, rulebook) }
        owned(listOfNotNull(pushed?.let { pushedAlong(squareOf(caster), it, rider.feet) }?.let { DndEvent.Moved(target, it.last(), 0, it) }))
    }
    Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction ->
        SystemResult(next = listOf(Next.Run(DndFrame.FleeFrom(target, caster.id))))
    is Spell.Resolution.Save.OnFail.Damages.Rider.DamageAtItsTurnEnd -> {
        val later = ActiveEffect.What.Changes(Modifier.DamageAtTurnEnd(rider.dice, rider.type))
        val effect = ActiveEffect(ActiveEffect.Source.ofSpell(spell), caster.id, later, ActiveEffect.Lasts.UntilEnded, nextTurnOf(target)?.copy(atItsTurnEnd = true))
        owned(listOf(DndEvent.EffectAdded(target, effect)))
    }
    is Spell.Resolution.Save.OnFail.Damages.Rider.Gives -> if (actors.getValue(target).immuneTo(rider.condition, rulebook)) {
        SystemResult()
    } else {
        val effect = ActiveEffect(
            ActiveEffect.Source.ofSpell(spell), caster.id, ActiveEffect.What.Has(rider.condition), ActiveEffect.Lasts.UntilEnded,
            combat?.let { ActiveEffect.RunsOut(caster.id, it.round + ROUNDS_A_MINUTE * rider.minutes) }, repeats = again,
        )
        owned(listOf(DndEvent.EffectAdded(target, effect)))
    }
    Spell.Resolution.Save.OnFail.Damages.Rider.LowersItsMaxHp, null -> SystemResult()
}

/**
 * [frame]'s creature's flight from the caster, its own move made with its Reaction, chosen where everyone stands now:
 * as on its own turn, as far as its full speed takes it ([squaresToMove]), it crawls while Prone, passes its allies and
 * creatures down or Incapacitated, and pays double for difficult terrain. It goes to the square it can reach farthest from the caster; of equals, the one whose
 * way provokes the fewest Opportunity Attacks, then the one nearest straight away from the caster, then the cheapest,
 * then the first found. Leaving a foe's reach so provokes an Opportunity Attack, made before the move, so one that
 * drops it stops it where it stood. Nothing where it has no Reaction left, is down, is held in place, or can get no
 * farther away, and it keeps its Reaction.
 */
internal fun DndState.fledFrom(frame: DndFrame.FleeFrom, rulebook: Rulebook): Stepped {
    val fleeing = actors.getValue(frame.actor)
    val from = squareOf(actors.getValue(frame.from))
    val start = combat?.placement?.positions?.get(fleeing.id)
    if (from == null || start == null || !fleeing.mayReact || fleeing.isDown || fleeing.isHeldInPlace) {
        return SystemResult()
    }
    val farther = fleeing.squaresToMove(this, rulebook, fleeing.fullStride(rulebook))
        .filter { it.reach.square.feetTo(from) > start.feetTo(from) }
        .map { it to provokedByWalking(fleeing, it, rulebook) }
    val (walk, attacks) = farther.minWithOrNull(
        compareByDescending<Pair<Walk, List<OpportunityAttack>>> { (walk, _) -> walk.reach.square.feetTo(from) }
            .thenBy { (_, attacks) -> attacks.size }
            .thenByDescending { (walk, _) -> straightAway(from, start, walk.reach.square) }
            .thenBy { (walk, _) -> walk.reach.feet },
    ) ?: return SystemResult()
    return SystemResult(
        events = listOf(Occurrence.Own(DndEvent.BudgetSpent(fleeing.id, Actor.Budget.Part.Reaction))),
        next = attacks.map { Next.Run(rollOf(it, fleeing.id)) } +
            Next.Run(DndFrame.FinishMove(fleeing.id, walk.reach.square, 0, walk.dragged, walk.pathFrom(start))),
    )
}

/** How nearly [to] lies straight away from [from] past [start]: the cosine of the angle between the two, at [from]. */
private fun straightAway(from: Square, start: Square, to: Square): Double {
    val (ax, ay) = (start.x - from.x).toDouble() to (start.y - from.y).toDouble()
    val (bx, by) = (to.x - from.x).toDouble() to (to.y - from.y).toDouble()
    return (ax * bx + ay * by) / (sqrt(ax * ax + ay * ay) * sqrt(bx * bx + by * by))
}

/** [events] as this creature's own, with nothing to run next. */
private fun owned(events: List<DndEvent>): Stepped = SystemResult(events = events.map { Occurrence.Own(it) })
