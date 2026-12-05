package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.OutcomeKey
import com.yonatankarp.reroll.story.plot.SceneId

/** A check in [scene] has no result for [outcome], so the story would have nowhere to go from it. */
data class UncoveredOutcome(val scene: SceneId, val outcome: OutcomeKey) : Finding
