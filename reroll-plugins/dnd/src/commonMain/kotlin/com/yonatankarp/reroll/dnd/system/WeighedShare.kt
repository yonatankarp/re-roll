package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The share of damage the party takes in the fight just started, weighed once as it starts: the difficulty's own, or
 * less in a fight under more pressure than the difficulty allows, just enough to bring it down to that. The run ends
 * with the player's character, so a party leaning on a player low on Hit Points is pressed harder: it counts as
 * holding only the player's share of the party. Only the party in the fight counts. Null for the difficulty's own share.
 */
internal fun DndState.weighedShare(rulebook: Rulebook): PartyShare? {
    val order = combat?.order.orEmpty()
    val party = actors.values.filter { it.side == Actor.Side.Party && !it.isDown && it.id in order }
    if (party.isEmpty()) return null
    val player = actors[ActorId.PLAYER]?.takeUnless { it.isDown || it.id !in order }
    val total = party.fold(0.0) { sum, it -> sum + it.hp }
    val frail = if (player == null) 1.0 else maxOf(1.0, total / (player.hp * party.size))
    val pressed = pressure(rulebook) * frail
    val most = difficulty.mostPressure
    return if (pressed > most) PartyShare.of(difficulty.share.fraction * most / pressed) else null
}
