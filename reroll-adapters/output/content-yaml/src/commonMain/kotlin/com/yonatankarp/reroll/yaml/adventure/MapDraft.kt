package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene

// The edges of the map a pin's place is counted between, as percentages of its width and height.
private const val EDGE = 100

/**
 * The adventure's map as `adventure.yaml` writes it: its [picture], which must be one of the plugin's own, and the
 * [pins] at the places of its scenes, each a scene's id and where on the picture it lies, never words of its own.
 */
internal class MapDraft(val picture: String, pins: List<Adventure.Pin>) {
    val pins: List<Adventure.Pin> = pins.toList()

    companion object {
        private val pin: Reads<Adventure.Pin> = Read.map {
            val scene = required("scene", Read.slug)
            val x = required("x", Read.whole(least = 0, most = EDGE))
            val y = required("y", Read.whole(least = 0, most = EDGE))
            done { Adventure.Pin(Scene.Id(scene.read), x.read, y.read) }
        }

        val map: Reads<MapDraft> = Read.map {
            val picture = required("picture", SceneDraft.art)
            val pins = required("pins", Read.list(least = 1, item = pin))
            done { MapDraft(picture.read, pins.read) }
        }
    }
}
