package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import kotlin.time.Instant

/**
 * What a save shows on its card, kept with it so the saves can be listed without playing any of them again: whether
 * the game kept it or the player did ([kind]), when ([savedAt]), the title of the scene the story stood in ([scene])
 * and its painting ([picture]), who was playing ([hero]: the player's sheet's title, the line under it and its first
 * figure), and whether the story had [ended]. Each of the words is there only when the run had it, and none is blank.
 */
data class SaveCard(
    val kind: Kind,
    val savedAt: Instant,
    val scene: String?,
    val picture: PicturePath?,
    val hero: String?,
    val ended: Boolean,
) {
    init {
        require(scene == null || scene.isNotBlank()) { "A save's scene is never blank" }
        require(hero == null || hero.isNotBlank()) { "A save's hero is never blank" }
    }

    /** Who kept a save. */
    enum class Kind {
        /** The game, after each answer, under its adventure's autosave. */
        Autosave,

        /** The player, under a name of the save's own. */
        Manual,
    }
}
