package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.story.scene.Scene

/** A check in [scene] has more than one result for [outcome], so the story couldn't tell which to follow. */
data class OutcomeCoveredTwice(val scene: Scene.Id, val outcome: Outcomes.Key) : Finding
