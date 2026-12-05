package com.yonatankarp.reroll.story.plot

import com.yonatankarp.reroll.kernel.system.SystemPredicate

/** A scene the story may cut to on its own while [condition] holds. */
class Beat<out P : SystemPredicate>(val id: BeatId, val scene: SceneId, val condition: Condition<P>?, val weight: Int) {
    init {
        require(weight >= 1) { "A beat needs a weight of 1 or more, not $weight" }
    }
}
