package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import kotlin.time.Instant

/**
 * What a save shows on its card, kept with it so the saves can be listed without playing any of them again: whether
 * the game kept it or the player did ([kind]), when ([savedAt]), the title of the scene the story stood in ([scene])
 * and its painting ([picture]), who was playing ([hero]: the player's sheet's title, the line under it and its first
 * figure), whether the story had [ended], and how many [steps] the player had played: the start and each answer.
 * Each of the words is there only when the run had it, and none is blank; a card kept before its steps were counted
 * has none.
 */
data class SaveCard(
    val kind: Kind,
    val savedAt: Instant,
    val scene: String?,
    val picture: PicturePath?,
    val hero: String?,
    val ended: Boolean,
    val steps: Int? = null,
) {
    init {
        require(steps == null || steps >= 1) { "A save holds at least its start" }
        require(scene == null || scene.isNotBlank()) { "A save's scene is never blank" }
        require(hero == null || hero.isNotBlank()) { "A save's hero is never blank" }
    }

    /** Who kept a save. */
    enum class Kind {
        /** The game, after each answer, under the run's own autosave. */
        Autosave,

        /** The player, under a name of the save's own. */
        Manual,
    }
}
