package com.yonatankarp.reroll.ui.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * The fighter Enter picks on [square], where several may stand: going round those there from the one [picked], the next
 * with something aimed at it or words for why not, or else the first there; none where no one stands there.
 */
internal fun nextOn(square: Combat.Square, fighters: List<Combat.Fighter>, picked: ActorId?): Combat.Fighter? {
    val here = fighters.filter { it.square == square }
    val after = here.indexOfFirst { it.id == picked } + 1
    return (here.drop(after) + here.take(after)).firstOrNull { it.aimedAt.isNotEmpty() || it.whyNot != null } ?: here.firstOrNull()
}
