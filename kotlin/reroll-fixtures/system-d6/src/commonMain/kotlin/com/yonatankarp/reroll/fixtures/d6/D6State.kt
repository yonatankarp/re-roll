package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.SystemState

/**
 * The luck each actor has. Luck is gained up to the most a whole number of the rules may be at a time, and again and
 * again, so it is counted past what such a number holds.
 */
data class D6State(val luck: Map<ActorId, Long>) : SystemState
