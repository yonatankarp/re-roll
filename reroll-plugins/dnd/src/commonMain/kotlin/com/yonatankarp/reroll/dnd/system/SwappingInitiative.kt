package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision

/**
 * What the player is asked right after Initiative is rolled for a fight starting in this state: with a feature that
 * lets it swap Initiative, as Alert, and not Incapacitated, whether to swap with an ally of the living party who is
 * neither down nor Incapacitated, or keep its place, each of them in the fight ([fielded], for those set [apart] where it is theirs): one the fight leaves out is not. Nothing is asked without such a feature or a willing ally. A
 * companion keeps its place: a swap inside the party only changes which of it goes first.
 */
internal fun DndState.initiativeSwap(apart: Boolean): Decision<DndFrame, DndResume>? {
    val player = actors[ActorId.PLAYER] ?: return null
    val fielded = fielded(apart).map { it.id }
    if (player.isIncapacitated || player.id !in fielded) return null
    val feature = player.build?.features?.firstOrNull { Passive.InitiativeSwap in it.passives } ?: return null
    val allies = actors.values.filter {
        it.side == Actor.Side.Party && it.id != player.id && !it.isDead && !it.isDown && !it.isIncapacitated && it.id in fielded
    }
    if (allies.isEmpty()) return null
    val swap = InitiativeSwap(player.id, allies.map { it.id })
    return Decision(
        "dnd5.5e:reaction:${player.id.value}:initiative",
        player.id,
        "${feature.name}: swap Initiative with an ally?",
        swap.options,
        swap,
    )
}
