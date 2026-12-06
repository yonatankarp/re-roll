package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.Outcomes
import com.yonatankarp.reroll.story.scene.Scene

/** A check in [scene] has no result for [outcome], so the story would have nowhere to go from it. */
data class UncoveredOutcome(val scene: Scene.Id, val outcome: Outcomes.Key) : Finding
