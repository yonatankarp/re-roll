package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.Presentation

/**
 * How the adventure in the plugin at [root] shows its [scenes]: each one's title where it writes one, and its painting
 * where its picture, under the plugin's folder, is one a picture is read as; a picture of another kind shows nothing.
 */
internal fun presentationOf(root: String, scenes: List<SceneDraft>): Presentation = Presentation(
    scenes.mapNotNull { scene -> scene.title?.let { scene.id to it } }.toMap(),
    scenes.mapNotNull { scene -> scene.art?.let { PicturePath.parse("$root/$it") }?.let { scene.id to it } }.toMap(),
)
