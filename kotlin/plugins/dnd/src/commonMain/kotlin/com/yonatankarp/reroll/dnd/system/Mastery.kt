package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.equipment.Weapon
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId

// Weapon mastery: what a weapon a character has mastered adds to a hit.

/**
 * The mastery property this creature can use with its [action]: the weapon's own, when the action is made with a
 * weapon its character has mastered; null for anything else.
 */
internal fun Actor.masteryOf(action: KnownAction.Id, rulebook: Rulebook): Weapon.Mastery? {
    val weapon: ContentId = when (action) {
        is KnownAction.Id.Wielded -> action.weapon
        is KnownAction.Id.Thrown -> action.weapon
        is KnownAction.Id.Printed, KnownAction.Id.UnarmedStrike, is KnownAction.Id.Cast -> return null
    }
    if (weapon !in build?.masteredWeapons.orEmpty()) return null
    return rulebook.weapon(weapon)?.mastery
}

/**
 * What [attacker]'s hit with its [action] on [target], having [dealt] that much damage, adds by its weapon's mastery:
 * Sap gives a target still up Disadvantage on its next attack, until the attacker's next turn; Vex, when the hit dealt
 * damage, gives the attacker Advantage on its next attack, until the end of its next turn. Neither is given again while
 * the first is still unused; Nick adds nothing to a hit. Nothing once the fight is over.
 */
internal fun DndState.masteryHit(
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    dealt: Int,
    rulebook: Rulebook,
): List<DndEvent> {
    if (combat == null) return emptyList()
    val hitting = actors[attacker] ?: return emptyList()
    val hit = actors[target] ?: return emptyList()
    val mastery = hitting.masteryOf(action, rulebook) ?: return emptyList()
    val source = ActiveEffect.Source.of("mastery:${mastery.name.lowercase()}")
    val unused = { actor: Actor -> actor.effects.none { it.source == source } }
    return when (mastery) {
        Weapon.Mastery.Sap -> if (!hit.isDown && unused(hit)) {
            val sapped = ActiveEffect(
                source, attacker, ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
                ActiveEffect.Lasts.UntilCastersNextTurn,
            )
            listOf(DndEvent.EffectAdded(target, sapped))
        } else {
            emptyList()
        }
        Weapon.Mastery.Vex -> if (dealt > 0 && unused(hitting)) {
            val vexing = ActiveEffect(
                source, attacker, ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack),
                ActiveEffect.Lasts.UntilCastersNextTurnEnds,
            )
            listOf(DndEvent.EffectAdded(attacker, vexing))
        } else {
            emptyList()
        }
        Weapon.Mastery.Nick -> emptyList()
    }
}

/** What an attack roll by [this] creature spends of its own: each effect on its next attack, in the order they came. */
internal fun Actor.nextAttackSpent(): List<DndEvent> = effects.filter { it.what in NEXT_ATTACK }
    .map { DndEvent.EffectEnded(id, it.source, null) }

/** Whether [this] creature's next attack has [modifier]: Advantage or Disadvantage. */
internal fun Actor.nextAttackHas(modifier: Modifier): Boolean = effects.any { it.what == ActiveEffect.What.Changes(modifier) }

private val NEXT_ATTACK = setOf(
    ActiveEffect.What.Changes(Modifier.AdvantageOnItsNextAttack),
    ActiveEffect.What.Changes(Modifier.DisadvantageOnItsNextAttack),
)
