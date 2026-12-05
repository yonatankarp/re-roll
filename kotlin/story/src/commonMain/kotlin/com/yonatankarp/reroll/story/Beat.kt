package com.yonatankarp.reroll.story

/** A scene the story may cut to on its own while [condition] holds. */
class Beat(val id: BeatId, val scene: SceneId, val condition: Condition?, val weight: Int) {
    init {
        require(weight >= 1) { "A beat needs a weight of 1 or more, not $weight" }
    }
}
