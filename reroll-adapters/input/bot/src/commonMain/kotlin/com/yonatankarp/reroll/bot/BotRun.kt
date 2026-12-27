package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input

/**
 * A run the bot played from [seed]: what it [put in][inputs], the start and each answer taken, so the run can be
 * played again, and what came of it.
 */
@ConsistentCopyVisibility
data class BotRun internal constructor(val seed: Seed, val inputs: List<Input>, val outcome: Outcome)
