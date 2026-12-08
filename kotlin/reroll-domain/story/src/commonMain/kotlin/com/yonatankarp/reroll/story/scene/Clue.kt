package com.yonatankarp.reroll.story.scene

/** One way a party can come by a secret: what they find, in [text], and the [scene] it lies in. */
class Clue(val scene: Scene.Id, val text: String) {
    init {
        require(text.isNotEmpty()) { "A clue in $scene needs a text" }
    }
}
