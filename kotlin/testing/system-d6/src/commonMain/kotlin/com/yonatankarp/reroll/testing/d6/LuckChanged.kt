package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.SystemEvent

data class LuckChanged(val actor: ActorId, val by: Int) : SystemEvent
