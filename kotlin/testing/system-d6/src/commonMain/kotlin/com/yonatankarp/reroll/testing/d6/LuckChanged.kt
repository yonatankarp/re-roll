package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.SystemEvent

data class LuckChanged(val actor: ActorId, val by: Int) : SystemEvent
