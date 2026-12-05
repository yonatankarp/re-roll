package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.OutcomeKey
import com.yonatankarp.reroll.story.plot.SceneId

/** A check in [scene] has more than one result for [outcome], so the story couldn't tell which to follow. */
data class OutcomeCoveredTwice(val scene: SceneId, val outcome: OutcomeKey) : Finding
