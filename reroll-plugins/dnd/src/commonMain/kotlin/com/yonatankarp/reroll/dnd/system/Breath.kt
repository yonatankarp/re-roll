package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.exhaustionEvents
import com.yonatankarp.reroll.kernel.event.Occurrence

// Breath in a fight wholly underwater: a creature that breathes only air holds its breath from the moment it is in the
// water, and once it runs out of breath it suffocates, a level of Exhaustion at the end of each of its turns, which it
// loses as the fight ends.

/** Whether [this] creature breathes underwater: its stat block says so, or a feature of its character lets it. */
internal fun Actor.breathesUnderwater(rulebook: Rulebook): Boolean =
    if (playsItsCharacter) Passive.WaterBreathing in passives else statBlock(rulebook).breathesWater

/**
 * The rounds [this] creature holds its breath: its stat block's printed minutes, or 1 plus its Constitution modifier
 * minutes, and at least 30 seconds; a minute is 10 rounds.
 */
internal fun Actor.breathRounds(rulebook: Rulebook): Int {
    val minutes = monster?.let { statBlock(rulebook).holdBreath } ?: (1 + numbers(rulebook).abilities[Ability.Constitution].modifier)
    return if (minutes >= 1) minutes * ROUNDS_A_MINUTE else HALF_A_MINUTE
}

/**
 * [this] creature as it comes into a fight underwater in [round]: holding its breath, until its turn in the round its
 * breath runs out, when it breathes only air; as it was when it breathes underwater.
 */
internal fun Actor.underwaterFrom(round: Int, rulebook: Rulebook): Actor =
    breathHeld(round, rulebook)?.let { copy(effects = effects + it) } ?: this

/** The breath [this] creature holds coming into a fight underwater in [round]: none when it breathes underwater. */
internal fun Actor.breathHeld(round: Int, rulebook: Rulebook): ActiveEffect? = ActiveEffect(
    BREATH, id, ActiveEffect.What.HoldingBreath, ActiveEffect.Lasts.UntilEnded,
    runsOut = ActiveEffect.RunsOut(id, round + breathRounds(rulebook)),
).takeUnless { breathesUnderwater(rulebook) }

/**
 * What suffocating does to [actor] as its turn ends in a fight underwater: a level of Exhaustion, marked as
 * suffocation's, once it has no breath left to hold and breathes only air; nothing for a dead creature, or one
 * immune to Exhaustion.
 */
internal fun DndState.suffocating(actor: Actor, rulebook: Rulebook): List<Occurrence<DndEvent>> {
    if (combat?.underwater != true || actor.isDead || actor.breathesUnderwater(rulebook)) return emptyList()
    if (actor.effects.any { it.what == ActiveEffect.What.HoldingBreath }) return emptyList()
    if (actor.build == null && actor.statBlock(rulebook).immuneToExhaustion) return emptyList()
    val mark = ActiveEffect(SUFFOCATION, actor.id, ActiveEffect.What.Suffocated, ActiveEffect.Lasts.UntilEnded)
    return listOf(Occurrence.Own(DndEvent.EffectAdded(actor.id, mark))) + actor.exhaustionEvents(1)
}

/**
 * The Exhaustion each living party member gained suffocating, lost as the fight in [this] state ends, since it can
 * breathe again.
 */
internal fun DndState.breathingAgain(): List<DndEvent> = actors.values
    // shortcut: the levels come off only as the fight ends, never mid-fight at an air pocket (weaker); upgrade when a
    // map marks air.
    .filter { it.side == Actor.Side.Party && !it.isDead }
    .mapNotNull { actor ->
        val gained = actor.suffocatedLevels
        DndEvent.ExhaustionChanged(actor.id, -gained).takeIf { gained > 0 }
    }

/** The levels of Exhaustion it gained suffocating, which come off once it breathes again. */
internal val Actor.suffocatedLevels: Int
    get() = minOf(effects.count { it.what == ActiveEffect.What.Suffocated }, exhaustion.levels)

private val BREATH = ActiveEffect.Source.of("breath")

private val SUFFOCATION = ActiveEffect.Source.of("suffocation")

private const val HALF_A_MINUTE = 5
