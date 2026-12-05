package com.yonatankarp.reroll.story.finding

import com.yonatankarp.reroll.story.plot.SceneId

/** Nothing in the adventure leads to [scene]. */
data class UnreachableScene(val scene: SceneId) : Finding
