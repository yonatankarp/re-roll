package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.spellcasting.Spell.Resolution.Attack.OnHit
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What [caster]'s hit with [action], cast with a slot of [slot] if levelled, leaves on [target] besides its damage: a
 * spell attack's rider, from the spell, until the end of the caster's next turn (a condition among them, given even
 * where another effect gives it already, and never to a target immune to it), or for a rider barring Opportunity
 * Attacks until the target's own next turn starts. Nothing for any other attack.
 */
internal fun DndState.riderOf(
    caster: Actor,
    action: KnownAction.Id,
    target: ActorId,
    slot: Spell.Level?,
    rulebook: Rulebook,
): List<DndEvent> {
    val spell = caster.spellOf(action) ?: return emptyList()
    val attack = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> resolves
        is Spell.Resolution.Save, is Spell.Resolution.Automatic -> null
    } ?: return emptyList()
    val onHit = attack.onHit ?: return emptyList()
    val source = ActiveEffect.Source.ofSpell(spell.id)
    val untilCastersNextTurnEnds = { modifier: Modifier ->
        ActiveEffect(source, caster.id, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersNextTurnEnds)
    }
    val effect = when (onHit) {
        OnHit.OpenToTheNextAttack -> untilCastersNextTurnEnds(Modifier.OpenToTheNextAttack)
        is OnHit.DamageAtItsTurnEnd -> {
            val later = checkNotNull(attack.laterDamageWith(spell.levelsAbove(checkNotNull(slot) { "$action is cast with a slot" })))
            untilCastersNextTurnEnds(Modifier.DamageAtTurnEnd(later.dice, later.type))
        }
        OnHit.NoHealing -> untilCastersNextTurnEnds(Modifier.NoHealing)
        is OnHit.Afflicts -> if (actors.getValue(target).immuneTo(onHit.condition, rulebook)) {
            return emptyList()
        } else {
            ActiveEffect(source, caster.id, ActiveEffect.What.Has(onHit.condition), ActiveEffect.Lasts.UntilCastersNextTurnEnds)
        }
        OnHit.NoOpportunityAttacks -> ActiveEffect(
            source, caster.id, ActiveEffect.What.Changes(Modifier.NoOpportunityAttacks), ActiveEffect.Lasts.UntilEnded,
            nextTurnOf(target),
        )
    }
    return listOf(DndEvent.EffectAdded(target, effect))
}

/**
 * The start of [target]'s next turn in the fight: in this round when its place in the order is still to come, else in
 * the next. None outside a fight.
 */
internal fun DndState.nextTurnOf(target: ActorId): ActiveEffect.RunsOut? {
    val combat = combat ?: return null
    val round = if (combat.order.indexOf(target) > combat.index) combat.round else combat.round + 1
    return ActiveEffect.RunsOut(target, round)
}
