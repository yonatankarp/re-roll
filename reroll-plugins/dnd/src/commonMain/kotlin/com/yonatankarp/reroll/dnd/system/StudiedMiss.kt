package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId

// A miss studied, as Studied Attacks: the creature missed is marked for the attacker's next attack roll against it.

/** Whether [this] creature learns from an attack roll that misses. */
internal val Actor.studiesItsMisses: Boolean get() = Passive.StudiedAttacks in build?.passives.orEmpty()

/**
 * What [attacker]'s miss at [target] teaches it in a fight: Advantage on its next attack roll against [target], still up,
 * until the end of its next turn, by marking the target ([Modifier.Vexed]).
 */
internal fun DndState.studied(attacker: ActorId, target: ActorId): List<DndEvent> {
    if (combat == null) return emptyList()
    val feature = actors[attacker]?.build?.features.orEmpty().firstOrNull { Passive.StudiedAttacks in it.passives } ?: return emptyList()
    if (actors[target]?.isDown != false) return emptyList()
    val opened = ActiveEffect(
        ActiveEffect.Source.of("feature:${feature.id}"), attacker,
        ActiveEffect.What.Changes(Modifier.Vexed), ActiveEffect.Lasts.UntilCastersNextTurnEnds,
    )
    return listOf(DndEvent.EffectAdded(target, opened))
}
