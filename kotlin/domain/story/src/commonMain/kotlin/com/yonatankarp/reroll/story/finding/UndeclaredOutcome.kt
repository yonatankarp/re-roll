package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.OutcomeName
import com.yonatankarp.reroll.story.plot.SceneId

/** A check in [scene] has a result called [name], which is neither an outcome of the system nor a group of them. */
data class UndeclaredOutcome(val scene: SceneId, val name: OutcomeName) : Finding
