package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice

/** What a system is given to make its starting state. */
class RunSetup(val party: List<ActorId>, val dice: Dice)
