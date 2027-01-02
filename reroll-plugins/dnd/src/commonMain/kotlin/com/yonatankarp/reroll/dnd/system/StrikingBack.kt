package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Reactions that strike back at the creature whose damage set them off, as Hellish Rebuke and Storm's Thunder: offered
// once the damage is dealt, the player asked, anyone else deciding at once.

/**
 * The offer [bearer] gets of striking back at [source] for the [amount] of damage it just took from it: none for no
 * damage, nor when [bearer] knows no spell cast with its Reaction on taking damage, has no feature that strikes back
 * ([Passive.StrikeBack]) and its stat block prints no save Reaction to damage ([savesBackOnDamage]). Whether it may still take one is looked at once the damage has landed ([reactionOffered]).
 */
internal fun DndState.strikeBackOffer(bearer: ActorId, source: ActorId, amount: Int, rulebook: Rulebook): DndFrame.OfferReaction? {
    if (amount <= 0) return null
    val actor = actors[bearer] ?: return null
    val knows = actor.spells(rulebook).any { it.trigger?.on == Spell.Trigger.On.Damaged } || actor.strikeBacks().any() ||
        actor.savesBackOnDamage(rulebook)
    return if (knows) DndFrame.OfferReaction(Trigger.Damaged(bearer, source, amount)) else null
}

/**
 * The Reactions [bearer] may take on taking damage from [source], in the order offered: a spell ([strikeBackFor]), then
 * each feature ([featureStrikesFor]).
 */
internal fun DndState.strikeBacksFor(bearer: Actor, source: ActorId, rulebook: Rulebook): List<Reaction> =
    listOfNotNull(strikeBackFor(bearer, source, rulebook)) + featureStrikesFor(bearer, source, rulebook)

/** Each feature of [this] creature's that strikes back, with what it does. */
private fun Actor.strikeBacks(): List<Pair<Feature, Passive.StrikeBack>> =
    build?.features.orEmpty().mapNotNull { feature -> feature.passives.filterIsInstance<Passive.StrikeBack>().firstOrNull()?.let { feature to it } }

/**
 * The features [bearer] may use to strike back at [source]: each that strikes back, with a use of its pool left, while
 * [source] is a foe within its reach of [bearer]'s square (and seen where it asks), and, for an attack, one of [bearer]'s
 * melee attacks reaches it ([retaliationOf]). None while [bearer] is down or Incapacitated, or has no Reaction, nor
 * when either has no square.
 */
private fun DndState.featureStrikesFor(bearer: Actor, source: ActorId, rulebook: Rulebook): List<Reaction.Feature> {
    val striker = actors[source] ?: return emptyList()
    if (bearer.isDown || bearer.isIncapacitated || !bearer.budget.reaction || striker.side == bearer.side) return emptyList()
    val feet = distance(bearer.id, source) ?: return emptyList()
    return bearer.strikeBacks().filter { (_, strikes) ->
        val used = strikes.spends?.let { bearer.hasUseLeft(it, rulebook) } ?: true
        val reaches = when (strikes.does) {
            is Passive.StrikeBack.Does.Damage -> true
            Passive.StrikeBack.Does.Attack -> retaliationOf(bearer, feet, rulebook) != null
        }
        feet <= strikes.feet && used && reaches && (!strikes.seen || seesCreature(bearer, striker, rulebook))
    }.map { (feature, _) -> Reaction.Feature(feature.id) }
}

/** How many feet lie between [one]'s square and [other]'s, if both have one. */
private fun DndState.distance(one: ActorId, other: ActorId): Int? {
    val positions = combat?.placement?.positions ?: return null
    return positions[one]?.let { from -> positions[other]?.let(from::feetTo) }
}

/**
 * The melee attack [attacker] makes striking back at a creature [feet] away: the first it may make an Opportunity
 * Attack with that reaches so far.
 * shortcut: the first such action, not one the player picks among its weapons and Unarmed Strike; upgrade with a pick
 * when a Retaliation hero is played.
 */
private fun retaliationOf(attacker: Actor, feet: Int, rulebook: Rulebook) =
    attacker.opportunityActions(rulebook).firstOrNull { it.attack.range.feet >= feet }

/**
 * The Reaction [bearer] may take on taking damage from [source]: casting the first spell it knows cast so, with the
 * lowest slot left, at the source alone, when the spell can strike it (within its range, on the side it strikes, not
 * behind Total Cover, of a type it strikes) and, where the spell or its trigger asks, [bearer] sees it. None while
 * [bearer] is down or Incapacitated, has no Reaction, no slot, or is barred from spells, or its hands are too full for
 * the spell ([handsTooFullFor]), or it lacks the spell's Material components ([hasMaterialFor]), nor on its own turn
 * once it has spent a slot this turn.
 * shortcut: a spell of this trigger cast with a spell attack, or without a slot through a feature, is not offered;
 * upgrade when one is written.
 */
internal fun DndState.strikeBackFor(bearer: Actor, source: ActorId, rulebook: Rulebook): Reaction.Cast? {
    val striker = actors[source] ?: return null
    val ownTurn = combat?.current == bearer.id
    if (bearer.isDown || bearer.isIncapacitated || !bearer.budget.reaction) return null
    if (bearer.barredFromSpells || (ownTurn && bearer.spentASlotThisTurn)) return null
    return bearer.spells(rulebook)
        .filter { it.trigger?.on == Spell.Trigger.On.Damaged && it.resolves !is Spell.Resolution.Attack }
        .filter { !bearer.handsTooFullFor(it, rulebook) && hasMaterialFor(bearer, it, rulebook) }
        .firstNotNullOfOrNull { spell ->
            val slot = bearer.slotToSpend(spell) ?: return@firstNotNullOfOrNull null
            val sees = !checkNotNull(spell.trigger).seen || seesCreature(bearer, striker, rulebook)
            val reached = inReachOf(bearer, spell, spell.side, rulebook).any { it.id == source }
            Reaction.Cast(spell.id, slot).takeIf { sees && reached }
        }
}

/** [frame]'s offer made: of striking back at damage taken ([strikeBackOffered]), or of a ward against a spell ([wardOffered]). */
internal fun reactionOffered(frame: DndFrame.OfferReaction, state: DndState, rulebook: Rulebook, dice: Dice): Stepped = when (val trigger = frame.trigger) {
    is Trigger.Damaged -> strikeBackOffered(trigger, state, rulebook, dice)
    is Trigger.Targeted -> state.wardOffered(trigger, rulebook)
    is Trigger.DamageRolled -> state.dodgeOffered(trigger, rulebook, dice)
}

/**
 * [trigger]'s offer made, if its bearer may still strike back now that the damage has landed ([strikeBackFor]): the
 * player is asked, anyone else takes it at once. A creature with none that prints a save Reaction to damage takes that
 * ([savedBackOnDamage]). None is made for no damage.
 */
private fun strikeBackOffered(trigger: Trigger.Damaged, state: DndState, rulebook: Rulebook, dice: Dice): Stepped {
    if (trigger.amount <= 0) return SystemResult()
    val bearer = state.actors[trigger.bearer] ?: return SystemResult()
    val strikes = state.strikeBacksFor(bearer, trigger.source, rulebook)
    if (strikes.isEmpty()) return state.savedBackOnDamage(bearer, trigger.source, rulebook, dice)
    if (bearer.id != ActorId.PLAYER) return SystemResult(next = listOf(Next.Run(DndFrame.React(bearer.id, strikes.first(), trigger))))
    val offer = ReactionOffer(bearer.id, trigger, strikes)
    val asked = Decision(
        "dnd5.5e:reaction:${bearer.id.value}:damaged",
        bearer.id,
        "You take ${trigger.amount} damage. Use your Reaction?",
        offer.options,
        offer,
    )
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/**
 * [reactor] striking back at [source] with [strike]'s spell: it spends its Reaction, then casts the spell at the source
 * alone with the slot offered, as any cast spends it.
 */
internal fun DndState.struckBack(reactor: ActorId, strike: Reaction.Cast, source: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val cast = cast(reactor, strike.spell, strike.slot, rulebook, dice) { listOf(DndFrame.Dart.Aimed.At(source)) }
    val spent = Occurrence.Own(DndEvent.BudgetSpent(reactor, Actor.Budget.Part.Reaction, strike.spell))
    return SystemResult(events = listOf(spent) + cast.events, next = cast.next)
}

/**
 * [reactor] striking back at [source] with [strike]'s feature: it spends a use of the feature's pool, if it has one,
 * then deals its dice to the source, which may strike back in turn and keeps Concentration through it, with its
 * Reaction spent; or it makes its melee attack at the source, as an Opportunity Attack is made, which spends the
 * Reaction itself. Nothing happens when it no longer strikes back.
 */
internal fun DndState.featureStruckBack(reactor: Actor, strike: Reaction.Feature, source: ActorId, rulebook: Rulebook, dice: Dice): Stepped {
    val strikes = reactor.strikeBacks().firstOrNull { (feature, _) -> feature.id == strike.feature }?.second ?: return SystemResult()
    val pool = listOfNotNull(strikes.spends?.let { DndEvent.ResourceSpent(reactor.id, Actor.Resource.of(it.name), 1) })
    return when (val does = strikes.does) {
        is Passive.StrikeBack.Does.Damage -> {
            val spent = (pool + DndEvent.BudgetSpent(reactor.id, Actor.Budget.Part.Reaction)).map { Occurrence.Own(it) }
            val dealt = afterOwn(spent).dealt(source, mapOf(does.type to does.dice.roll(dice, 1)), critical = false, rulebook, dice)
            val damage = dealt.damageTo(source)
            val after = afterOwn(spent + dealt)
            val next = listOfNotNull(after.strikeBackOffer(source, reactor.id, damage, rulebook), after.concentrationTested(source, damage)) +
                DndFrame.CheckCombatEnd
            SystemResult(events = spent + dealt, next = next.map { Next.Run(it) })
        }
        Passive.StrikeBack.Does.Attack -> {
            val feet = distance(reactor.id, source) ?: return SystemResult()
            val action = retaliationOf(reactor, feet, rulebook) ?: return SystemResult()
            val attack = DndFrame.AttackRoll(reactor.id, action.id, source, opportunity = true)
            SystemResult(events = pool.map { Occurrence.Own(it) }, next = listOf(Next.Run(attack)))
        }
    }
}
