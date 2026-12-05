package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.OutcomeKey

/** A check in [scene] has more than one result for [outcome], so the story couldn't tell which to follow. */
data class OutcomeCoveredTwice(val scene: SceneId, val outcome: OutcomeKey) : Finding
