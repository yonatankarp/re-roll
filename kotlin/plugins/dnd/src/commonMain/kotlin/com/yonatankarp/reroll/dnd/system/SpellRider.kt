package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * What [this] creature's hit with [action], cast with a slot of [slot] if levelled, leaves on [target] besides its
 * damage: a spell attack's rider, from the spell, until the end of the caster's next turn. Nothing for any other attack.
 */
internal fun Actor.riderOf(action: KnownAction.Id, target: ActorId, slot: Spell.Level?): List<DndEvent> {
    val spell = spellOf(action) ?: return emptyList()
    val onHit = when (val resolves = spell.resolves) {
        is Spell.Resolution.Attack -> resolves.onHit
        is Spell.Resolution.Save, is Spell.Resolution.Automatic -> null
    } ?: return emptyList()
    val modifier = when (onHit) {
        Spell.Resolution.Attack.OnHit.OpenToTheNextAttack -> Modifier.OpenToTheNextAttack
        is Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd -> {
            val later = checkNotNull(spell.laterDamageWith(checkNotNull(slot) { "$action is cast with a slot" }))
            Modifier.DamageAtTurnEnd(later.dice, later.type)
        }
    }
    val effect = ActiveEffect(
        ActiveEffect.Source.of(action.key), id, ActiveEffect.What.Changes(modifier), ActiveEffect.Lasts.UntilCastersNextTurnEnds,
    )
    return listOf(DndEvent.EffectAdded(target, effect))
}
