package com.yonatankarp.reroll.fixtures.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.SystemState

data class D6State(val luck: Map<ActorId, Int>) : SystemState
