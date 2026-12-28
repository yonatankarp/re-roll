package com.yonatankarp.reroll.application.port.input.play

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.story.scene.Scene

/** The adventure's map: its [picture], and a pin at the place of each of the scenes it shows, in the adventure's order. */
data class AdventureMap(val picture: PicturePath, val pins: List<Pin>) {
    /**
     * A pin at the place of [scene], [x] across and [y] down as percentages of the map's width and height: the scene's
     * [title], and whether the party has [visited] it.
     */
    data class Pin(val scene: Scene.Id, val title: String, val visited: Boolean, val x: Int, val y: Int)
}
