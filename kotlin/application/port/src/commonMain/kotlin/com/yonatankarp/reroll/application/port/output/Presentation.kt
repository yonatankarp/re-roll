package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.story.scene.Scene

/**
 * How an adventure's scenes are shown, kept beside its story since no rule reads it: the title of each scene that
 * writes one ([titles]) and the painting of each that shows one ([pictures]). Its maps are kept as they are now
 * whatever becomes of those given.
 */
class Presentation(titles: Map<Scene.Id, String>, pictures: Map<Scene.Id, PicturePath>) {
    private val titles: Map<Scene.Id, String> = titles.toMap()
    private val pictures: Map<Scene.Id, PicturePath> = pictures.toMap()

    /** The title of [scene]: its own, or else its id read as words, each dash a space and the first letter a capital. */
    fun title(scene: Scene.Id): String =
        titles[scene] ?: scene.toString().replace('-', ' ').replaceFirstChar { it.uppercase() }

    /** The painting [scene] shows, or none. */
    fun picture(scene: Scene.Id): PicturePath? = pictures[scene]
}
