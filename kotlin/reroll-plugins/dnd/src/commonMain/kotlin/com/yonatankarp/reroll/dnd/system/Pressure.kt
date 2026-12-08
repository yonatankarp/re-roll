package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState

/**
 * How hard this fight presses the party: the rounds the party likely needs to drop its foes over the rounds the foes
 * need to drop it (at least half a round), each side's Hit Points over the other's threat a round (at least 1). Above 1
 * the party is losing. Only those still standing count.
 */
internal fun DndState.pressure(rulebook: Rulebook): Double {
    val standing = combat?.order.orEmpty().map(actors::getValue).filter { !it.isDown }
    val party = standing.filter { it.side == Actor.Side.Party }
    val foes = standing.filter { it.side != Actor.Side.Party }.filter(knownBy(Actor.Side.Party, rulebook))
    val partyDamage = maxOf(1.0, party.fold(0.0) { sum, it -> sum + threat(it, rulebook) })
    val foesDamage = maxOf(1.0, foes.fold(0.0) { sum, it -> sum + threat(it, rulebook) })
    val toWin = foes.fold(0.0) { sum, it -> sum + it.hp } / partyDamage
    val toLose = party.fold(0.0) { sum, it -> sum + it.hp } / foesDamage
    return toWin / maxOf(HALF_A_ROUND, toLose)
}

private const val HALF_A_ROUND = 0.5
