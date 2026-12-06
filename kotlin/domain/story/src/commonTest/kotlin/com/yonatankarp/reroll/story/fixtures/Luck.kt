package com.yonatankarp.reroll.story.fixtures

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.LuckChanged

/** The d6 system's own effect, as an adventure writes it among the story's. */
internal fun gainLuck(amount: Int) = system(GainLuck(amount))

/** The d6 system saying the player's luck changed, as a result lists it. */
internal fun luckChanged(by: Int) = Occurrence.Own(LuckChanged(ActorId.PLAYER, by))
