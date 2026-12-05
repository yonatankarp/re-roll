package com.yonatankarp.reroll.story

/** Nothing in the adventure leads to [scene]. */
data class UnreachableScene(val scene: SceneId) : Finding
