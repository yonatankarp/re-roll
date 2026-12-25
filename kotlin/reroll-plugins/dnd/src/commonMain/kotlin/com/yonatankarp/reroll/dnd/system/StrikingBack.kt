package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.sight.seesCreature
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Reactions that strike back at the creature whose damage set them off, as Hellish Rebuke: offered once the damage
// is dealt, the player asked, anyone else deciding at once.

/**
 * The offer [bearer] gets of striking back at [source] for the [amount] of damage it just took from it: none for no
 * damage, nor when [bearer] knows no spell cast with its Reaction on taking damage. Whether it may still take one is
 * looked at once the damage has landed ([reactionOffered]).
 */
internal fun DndState.strikeBackOffer(bearer: ActorId, source: ActorId, amount: Int, rulebook: Rulebook): DndFrame.OfferReaction? {
    if (amount <= 0) return null
    val knows = actors[bearer]?.spells(rulebook).orEmpty().any { it.trigger?.on == Spell.Trigger.On.Damaged }
    return if (knows) DndFrame.OfferReaction(Trigger.Damaged(bearer, source, amount)) else null
}

/**
 * The Reaction [bearer] may take on taking damage from [source]: casting the first spell it knows cast so, with the
 * lowest slot left, at the source alone, when the spell can strike it (within its range, on the side it strikes, not
 * behind Total Cover, of a type it strikes) and, where the spell or its trigger asks, [bearer] sees it. None while
 * [bearer] is down or Incapacitated, has no Reaction, no slot, or is barred from spells, or its hands are too full for
 * the spell ([handsTooFullFor]), nor on its own turn once it has spent a slot this turn.
 * shortcut: a spell of this trigger cast with a spell attack, or without a slot through a feature, is not offered;
 * upgrade when one is written.
 */
internal fun DndState.strikeBackFor(bearer: Actor, source: ActorId, rulebook: Rulebook): Reaction.Cast? {
    val striker = actors[source] ?: return null
    val ownTurn = combat?.current == bearer.id
    if (bearer.isDown || bearer.isIncapacitated || !bearer.budget.reaction) return null
    if (bearer.effects.any { it.modifier == Modifier.NoSpells } || (ownTurn && bearer.spentASlotThisTurn)) return null
    return bearer.spells(rulebook)
        .filter { it.trigger?.on == Spell.Trigger.On.Damaged && it.resolves !is Spell.Resolution.Attack && !bearer.handsTooFullFor(it, rulebook) }
        .firstNotNullOfOrNull { spell ->
            val slot = bearer.slotToSpend(spell) ?: return@firstNotNullOfOrNull null
            val sees = !checkNotNull(spell.trigger).seen || seesCreature(bearer, striker, rulebook)
            val reached = inReachOf(bearer, spell, spell.side, rulebook).any { it.id == source }
            Reaction.Cast(spell.id, slot).takeIf { sees && reached }
        }
}

/**
 * [frame]'s offer made, if its bearer may still strike back now that the damage has landed ([strikeBackFor]): the
 * player is asked, anyone else takes it at once. None is made for no damage.
 */
internal fun reactionOffered(frame: DndFrame.OfferReaction, state: DndState, rulebook: Rulebook): Stepped {
    val trigger = frame.trigger
    if (trigger.amount <= 0) return SystemResult()
    val bearer = state.actors[trigger.bearer] ?: return SystemResult()
    val strike = state.strikeBackFor(bearer, trigger.source, rulebook) ?: return SystemResult()
    if (bearer.id != ActorId.PLAYER) return SystemResult(next = listOf(Next.Run(DndFrame.React(bearer.id, strike, trigger))))
    val offer = ReactionOffer(bearer.id, trigger, listOf(strike))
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
