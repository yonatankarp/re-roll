package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Spells cast with the Reaction on being targeted by a named spell, as Shield on Magic Missile: offered before any of
// the spell lands, the player asked, anyone else deciding at once; the one who cast it takes none of that spell's
// damage until its next turn starts.

/**
 * The Reaction [this] creature may take on being targeted by [spell]: casting the first spell it knows cast so that
 * answers [spell] and raises its Armor Class, with the lowest slot left that will do. None while it has no Reaction or
 * no such slot or is Incapacitated, nor with its hands too full for the ward ([handsTooFullFor]) or without what its
 * Material components ask ([hasFreeMaterialFor]), nor while [spell] already does it no damage ([untouchedBy]).
 */
internal fun Actor.wardAgainst(spell: Spell.Id, rulebook: Rulebook): Reaction.Cast? {
    if (!budget.reaction || isIncapacitated || untouchedBy(spell, rulebook)) return null
    return spells(rulebook).firstNotNullOfOrNull { ward ->
        ward.takeIf { it.trigger?.targetedBy == spell && raisedBy(it) != null && !handsTooFullFor(it, rulebook) && hasFreeMaterialFor(it, rulebook) }
            ?.let { slotToSpend(it) }?.let { Reaction.Cast(ward.id, it) }
    }
}

/** Whether [this] creature is warded against [spell]: it has the effect of a spell of its own that answers [spell]. */
internal fun Actor.untouchedBy(spell: Spell.Id, rulebook: Rulebook): Boolean = spells(rulebook).any { ward ->
    ward.trigger?.targetedBy == spell && effects.any { it.source == ActiveEffect.Source.ofSpell(ward.id) && it.caster == id }
}

/**
 * The offers [caster]'s [spell] makes before it lands on [targets]: one for each, in the order first aimed at, that has
 * a ward against it ([wardAgainst]).
 */
internal fun DndState.wardsOffered(caster: ActorId, spell: Spell.Id, targets: List<ActorId>, rulebook: Rulebook): List<DndFrame.OfferReaction> =
    targets.distinct().filter { actors[it]?.wardAgainst(spell, rulebook) != null }
        .map { DndFrame.OfferReaction(Trigger.Targeted(it, caster, spell)) }

/**
 * A [DndEvent.Warded] for each of [targets], in the order first aimed at, that a ward cast before already keeps
 * [spell] off ([untouchedBy]), told as the spell is cast; one down is left to the spell, which passes it by.
 */
internal fun DndState.wardedAlready(spell: Spell.Id, targets: List<ActorId>, rulebook: Rulebook): List<Occurrence<DndEvent>> =
    targets.distinct().filter { target -> actors[target]?.let { !it.isDown && it.untouchedBy(spell, rulebook) } == true }
        .map { Occurrence.Own(DndEvent.Warded(it, spell)) }

/**
 * [trigger]'s offer made, if its target may still ward itself now ([wardAgainst]): the player is asked, anyone else
 * casts it at once.
 */
internal fun DndState.wardOffered(trigger: Trigger.Targeted, rulebook: Rulebook): Stepped {
    val target = actors[trigger.target] ?: return SystemResult()
    val ward = target.wardAgainst(trigger.spell, rulebook) ?: return SystemResult()
    if (target.id != ActorId.PLAYER) return SystemResult(next = listOf(Next.Run(DndFrame.React(target.id, ward, trigger))))
    val offer = ReactionOffer(target.id, trigger, listOf(ward))
    val asked = Decision(
        "dnd5.5e:reaction:${target.id.value}:targeted",
        target.id,
        "${spellNameOf(trigger, rulebook)} targets you. Use your Reaction?",
        offer.options,
        offer,
    )
    return SystemResult(next = listOf(Next.Ask(asked)))
}

/**
 * [trigger]'s ward cast ([wardCast]) and told stopping the spell, while its target may still cast it; otherwise the spell is let pass. Nothing comes
 * after: the spell's darts or its sure action land next, doing it no damage.
 */
internal fun DndState.warded(reactor: ActorId, reaction: Reaction, trigger: Trigger.Targeted, rulebook: Rulebook): Stepped {
    val warding = actors[reactor]?.takeIf { it.id == trigger.target }
    val ward = warding?.wardAgainst(trigger.spell, rulebook)?.takeIf { it == reaction } ?: return SystemResult()
    return SystemResult(events = (warding.wardCast(ward, rulebook) + DndEvent.Warded(warding.id, trigger.spell)).map { Occurrence.Own(it) })
}

/**
 * The name [trigger]'s spell goes by: that of the sure action its source's stat block prints for it.
 * shortcut: a spell cast with darts by a creature with a build is named by its id, as the rules hold no spell's name;
 * upgrade when a spell keeps its name.
 */
private fun DndState.spellNameOf(trigger: Trigger.Targeted, rulebook: Rulebook): String {
    val source = actors[trigger.source]?.takeIf { it.build == null }
    return source?.statBlock(rulebook)?.sureActions?.values?.firstOrNull { it.spell == trigger.spell }?.name ?: trigger.spell.name
}
