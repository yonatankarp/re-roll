package com.yonatankarp.reroll.story

import com.yonatankarp.reroll.kernel.system.OutcomeKey

/** A check in [scene] has no result for [outcome], so the story would have nowhere to go from it. */
data class UncoveredOutcome(val scene: SceneId, val outcome: OutcomeKey) : Finding
