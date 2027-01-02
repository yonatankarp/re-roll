package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.sight.feetBetween
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence

// Grappling and shoving with an Unarmed Strike, and escaping a grapple.

/** What a grapple made with an Unarmed Strike comes from. */
internal val GRAPPLE_SOURCE: ActiveEffect.Source = ActiveEffect.Source.ofTactic("grapple")

private val SHOVE_SOURCE = ActiveEffect.Source.ofTactic("shove")

/**
 * The grapples holding [this] creature, one for each grappler and source: the effects that give it the Grappled
 * condition, in the order they came.
 */
internal fun Actor.grapples(): List<ActiveEffect> =
    effects.filter { it.what == ActiveEffect.What.Has(Condition.Grappled) }.distinctBy { it.caster to it.source }

/**
 * Whether [this] creature's [action] may not target [target]: a stat block's action printed to spare a creature its
 * monster grapples, at one it grapples.
 */
internal fun Actor.spares(action: KnownAction.Id, target: Actor, rulebook: Rulebook): Boolean {
    val printed = (action as? KnownAction.Id.Printed)?.let { place -> playedStatBlock(rulebook)?.action(place.index) }
    return printed?.sparesItsGrappled == true && target.grapples().any { it.caster == id }
}

/**
 * The DC to escape [grapple] in [state]: the one its grappler's stat block prints for the action that grappled, or else
 * 8, the grappler's Strength modifier and its proficiency bonus, as an Unarmed Strike's; 10 when the grappler is gone.
 */
internal fun DndState.escapeDc(grapple: ActiveEffect, rulebook: Rulebook): Dc {
    val grappler = actors[grapple.caster] ?: return Dc.of(GRAPPLER_GONE)
    return grappler.printedGrapple(grapple, rulebook)?.grapple?.escape ?: grappler.unarmedDc(rulebook)
}

/** The stat block action of [this] grappler whose hit left [grapple]; null for a grapple no printed action made. */
private fun Actor.printedGrapple(grapple: ActiveEffect, rulebook: Rulebook): Monster.Action? =
    grapple.source.printedPlace?.let { place -> playedStatBlock(rulebook)?.action(place) }

/**
 * [hitting]'s hit on [target] with [action], a stat block action printed to grapple, once its damage is [dealt]: Grappled
 * by it until it escapes or the grapple ends, unless the hit killed it, it is immune to being Grappled, it is larger than
 * the action holds, or the action holds it already; with it, each condition the action holds it with, but one it is immune
 * to, ended with the grapple. The action lets go of any other creature it holds first: one creature per grappling action.
 */
internal fun DndState.grappledOnAHit(
    hitting: Actor,
    action: KnownAction.Id,
    target: ActorId,
    dealt: List<Occurrence<DndEvent>>,
    rulebook: Rulebook,
): List<Occurrence<DndEvent>> {
    val place = (action as? KnownAction.Id.Printed)?.index ?: return emptyList()
    val grapple = hitting.playedStatBlock(rulebook)?.action(place)?.grapple ?: return emptyList()
    val source = ActiveEffect.Source.ofPrintedGrapple(place)
    val held = afterOwn(dealt).actors.getValue(target)
    val holds = !held.isDead && !held.immuneTo(Condition.Grappled, rulebook) &&
        (grapple.largest == null || held.noLargerThan(grapple.largest, rulebook)) &&
        held.grapples().none { it.caster == hitting.id && it.source == source }
    if (!holds) return emptyList()
    val effect = ActiveEffect(source, hitting.id, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded)
    val others = actors.values.filter { other -> other.grapples().any { it.caster == hitting.id && it.source == source } }
    // shortcut: one creature per grappling action (SRD One Grapple per Hand), upgrade when parts are counted.
    val letGo = others.map { DndEvent.EffectEnded(it.id, source, hitting.id) }
    // Each condition held with it shares the grapple's source, so whatever ends the grapple ends it too.
    val tied = grapple.whileHeld.filterNot { held.immuneTo(it, rulebook) }
        .map { DndEvent.EffectAdded(target, effect.copy(what = ActiveEffect.What.Has(it))) }
    return (letGo + DndEvent.EffectAdded(target, effect) + tied).map { Occurrence.Own(it) }
}

/**
 * [this] creature's DC for a Grapple or a Shove: 8, its Strength modifier (a character's Dexterity's when greater under
 * Martial Arts) and its proficiency bonus; a character in a form, the form's.
 */
internal fun Actor.unarmedDc(rulebook: Rulebook): Dc {
    val build = build?.takeIf { playsItsCharacter }
    val (strength, proficiency) = if (build != null) {
        build.abilities[unarmedAbility(rulebook) ?: Ability.Strength].modifier to build.proficiency
    } else {
        statBlock(rulebook).stats().let { it.abilities[Ability.Strength].modifier to it.proficiency }
    }
    return Dc.of(DC_BASE + strength + proficiency)
}

/** Each grapple holding [this] creature, offered to escape. */
internal fun Actor.escaping(state: DndState, rulebook: Rulebook): List<TurnChoice> =
    grapples().map { TurnChoice.Escape(it.caster, it.source, state.escapeDc(it, rulebook), it.caster in state.actors) }

/**
 * What [this] creature may grapple or shove, each an Unarmed Strike: each foe it may attack ([foesOf]) within 5 feet and
 * no more than one size larger than it, in the order, grappled unless it holds it already, shoved Prone unless it is
 * Prone, and shoved away where it can be pushed.
 */
internal fun Actor.grapplingAndShoving(state: DndState, rulebook: Rulebook): List<TurnChoice> {
    val combat = state.combat ?: return emptyList()
    val largest = oneSizeUp(rulebook) ?: return emptyList()
    val dc = unarmedDc(rulebook)
    val from = combat.placement.positions[id]
    return state.foesOf(this, rulebook)
        .filter { state.feetBetween(this, it) <= BESIDE && it.noLargerThan(largest, rulebook) }
        .flatMap { foe ->
            val held = foe.effects.any { it.source == GRAPPLE_SOURCE && it.caster == id }
            val pushable = state.pushedAlong(from, foe, SHOVE) != null
            listOfNotNull(
                TurnChoice.Grapple(foe.id, dc).takeUnless { held },
                TurnChoice.Shove(foe.id, TurnChoice.Shove.How.Prone, dc).takeUnless { foe.has(Condition.Prone) },
                TurnChoice.Shove(foe.id, TurnChoice.Shove.How.Away, dc).takeIf { pushable },
            )
        }
}

/**
 * [grappler]'s Grapple of [held]: a save against [dc] with the better of its Strength and Dexterity, or Grappled, unless
 * it is immune to being Grappled. The save forced on a foe extends what the grappler keeps up turn by turn.
 */
internal fun DndState.grappled(grappler: ActorId, held: ActorId, dc: Dc, rulebook: Rulebook, dice: Dice): List<Occurrence<DndEvent>> {
    val target = actors.getValue(held)
    val immune = target.immuneTo(Condition.Grappled, rulebook)
    val save = target.rollSave(target.betterSave(rulebook), dc, this, rulebook, dice, stakes = if (immune) Stakes.Harmless else Stakes.Lasting)
    val effect = ActiveEffect(GRAPPLE_SOURCE, grappler, ActiveEffect.What.Has(Condition.Grappled), ActiveEffect.Lasts.UntilEnded)
    val forced = save.events + extendedBy(grappler, held)
    val holds = !save.saved && !immune
    return (forced + if (holds) listOf(DndEvent.EffectAdded(held, effect)) else emptyList()).map { Occurrence.Own(it) }
}

/**
 * [shover]'s Shove of [shoved]: a save against [dc] with the better of its Strength and Dexterity, or Prone, unless it is
 * immune to being Prone, or pushed 5 feet away, as [how] says. The save forced on a foe extends what the shover keeps up
 * turn by turn.
 */
internal fun DndState.shoved(
    shover: ActorId,
    shoved: ActorId,
    how: TurnChoice.Shove.How,
    dc: Dc,
    rulebook: Rulebook,
    dice: Dice,
): List<Occurrence<DndEvent>> {
    val target = actors.getValue(shoved)
    val result = when (how) {
        TurnChoice.Shove.How.Prone -> listOf(
            DndEvent.EffectAdded(
                shoved, ActiveEffect(SHOVE_SOURCE, shover, ActiveEffect.What.Has(Condition.Prone), ActiveEffect.Lasts.UntilEnded),
            ),
        ).takeUnless { target.immuneTo(Condition.Prone, rulebook) }.orEmpty()
        TurnChoice.Shove.How.Away -> {
            val from = combat?.placement?.positions?.get(shover)
            listOfNotNull(pushedAlong(from, target, SHOVE)?.let { DndEvent.Moved(shoved, it.last(), 0, it) })
        }
    }
    val save = target.rollSave(target.betterSave(rulebook), dc, this, rulebook, dice, stakes = if (result.isEmpty()) Stakes.Harmless else Stakes.Lasting)
    val forced = save.events + extendedBy(shover, shoved)
    if (save.saved) return forced.map { Occurrence.Own(it) }
    return (forced + result).map { Occurrence.Own(it) }
}

/**
 * [escaper]'s check to escape [grappler]'s grapple left by [source]: Athletics or Acrobatics, whichever it adds more to
 * (Athletics on a tie), against the escape DC, with Advantage where a Luck Point was spent on it ([lucky]); a success
 * ends the grapple.
 */
internal fun DndState.escaped(
    escaper: ActorId,
    grappler: ActorId,
    source: ActiveEffect.Source,
    rulebook: Rulebook,
    dice: Dice,
    lucky: Boolean = false,
): List<Occurrence<DndEvent>> {
    val actor = actors.getValue(escaper)
    val grapple = checkNotNull(actor.grapples().find { it.caster == grappler && it.source == source }) {
        "${escaper.value} isn't held by ${grappler.value}"
    }
    val skill = actor.escapeSkill(rulebook)
    val escape = DndEvent.RollReported.Against.Check.Made.ToEscape(skill)
    val rolled = checkedInAFight(actor, DndCheck.OfSkill(skill, escapeDc(grapple, rulebook)), rulebook, dice, made = escape, lucky = lucky)
    val freed = Occurrence.Own(DndEvent.EffectEnded(escaper, source, grappler))
    return if (rolled.success) rolled.events + freed else rolled.events
}

/**
 * The grapples that end as the fight is looked at: each holding a creature in the order whose grappler is gone, down or
 * Incapacitated, or farther from it than the grapple holds: as far as the printed action that grappled reaches, and 5
 * feet for any other.
 */
internal fun DndState.releasedGrapples(rulebook: Rulebook): List<DndEvent> = combat?.order.orEmpty().mapNotNull(actors::get).flatMap { held ->
    held.grapples().mapNotNull { grapple ->
        val grappler = actors[grapple.caster]
        val holds = grappler != null && !grappler.isDown && !grappler.isIncapacitated &&
            feetBetween(grappler, held) <= maxOf(BESIDE, grappler.printedGrapple(grapple, rulebook)?.attack?.range?.feet ?: 0)
        if (holds) null else DndEvent.EffectEnded(held.id, grapple.source, grapple.caster)
    }
}

/** The better of [this] creature's Strength and Dexterity saves: Strength unless Dexterity's is higher. */
internal fun Actor.betterSave(rulebook: Rulebook): Ability =
    if (saveBonus(Ability.Dexterity, rulebook) > saveBonus(Ability.Strength, rulebook)) Ability.Dexterity else Ability.Strength

/** Its size: its species' for a character, its stat block's for a monster or a character in a form; null where neither is written. */
internal fun Actor.size(rulebook: Rulebook): Size? = build?.takeIf { playsItsCharacter }?.species?.size ?: playedStatBlock(rulebook)?.size

/**
 * Whether [this] creature is no larger than [largest]: never where its size is unknown, so a size limit never moves or
 * holds a creature it might not (weaker than printed).
 */
internal fun Actor.noLargerThan(largest: Size, rulebook: Rulebook): Boolean = size(rulebook)?.let { it <= largest } == true

/** One size larger than [this] creature, the largest it may grapple or shove: null where its size is unknown. */
private fun Actor.oneSizeUp(rulebook: Rulebook): Size? = size(rulebook)?.let { Size.entries.getOrElse(it.ordinal + 1) { _ -> it } }

/**
 * The squares [target] is pushed through [feet] straight away from [from], from its own to where it ends up: null when
 * it can't move, or either has no square.
 */
internal fun DndState.pushedAlong(from: Square?, target: Actor, feet: Int): List<Square>? {
    val combat = combat ?: return null
    val start = combat.placement.positions[target.id] ?: return null
    if (from == null) return null
    val blocked = actors.values.filter { it.id != target.id && !it.isDead }.mapNotNull { combat.placement.positions[it.id] }
    return combat.terrain.pushed(from, start, feet, blocked.toSet())
}

private const val DC_BASE = 8

private const val GRAPPLER_GONE = 10

private const val BESIDE = 5

private const val SHOVE = 5

/** The skill [this] creature escapes a grapple with: Athletics or Acrobatics, whichever it adds more to, Athletics on a tie. */
internal fun Actor.escapeSkill(rulebook: Rulebook): Skill {
    // shortcut: it weighs the bonuses alone, not the face a skill's d20 counts as at the least, as Reliable Talent's
    // (weaker than printed); upgrade when the creature picks the skill itself.
    val athletics = checkBonus(Ability.Strength, Skill.Athletics, rulebook) >= checkBonus(Ability.Dexterity, Skill.Acrobatics, rulebook)
    return if (athletics) Skill.Athletics else Skill.Acrobatics
}
