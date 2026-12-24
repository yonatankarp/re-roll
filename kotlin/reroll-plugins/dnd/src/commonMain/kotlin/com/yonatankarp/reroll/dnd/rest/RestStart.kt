package com.yonatankarp.reroll.dnd.rest

import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * How each member of the party who began a rest began it: its [Member.hp], at least the 1 Hit Point a rest needs to
 * start, and the Hit Dice it had spent then.
 */
data class RestStart(val members: Map<ActorId, Member>) {
    /** A member's [hp] and the [hitDiceSpent] it had spent as the rest began. */
    data class Member(val hp: Int, val hitDiceSpent: Int) {
        init {
            require(hp >= 1) { "A creature begins a rest with 1 or more Hit Points, not $hp" }
            require(hitDiceSpent >= 0) { "A creature has spent 0 or more Hit Dice, not $hitDiceSpent" }
        }
    }
}
