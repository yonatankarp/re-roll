package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice

/**
 * What a system is given to make its starting state: the option chosen for each of its [settings], who is in the
 * [party], and the [dice] to roll.
 */
class RunSetup(val settings: Map<SystemSetting.Id, Option.Id>, val party: List<PartyMember>, val dice: Dice)
