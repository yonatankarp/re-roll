package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.SystemState

data class D6State(val luck: Map<ActorId, Int>) : SystemState
