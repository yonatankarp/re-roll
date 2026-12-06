package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.kernel.system.Outcomes
import com.yonatankarp.reroll.story.scene.Scene

/** A check in [scene] has a result called [name], which is neither an outcome of the system nor a group of them. */
data class UndeclaredOutcome(val scene: Scene.Id, val name: Outcomes.Name) : Finding
