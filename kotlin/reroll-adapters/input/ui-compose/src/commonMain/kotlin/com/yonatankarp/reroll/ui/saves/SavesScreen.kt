package com.yonatankarp.reroll.ui.saves

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.ui.frame.Notice

/** What the saves screen shows. */
sealed interface SavesScreen {
    /** The saves are still being listed. */
    data object Listing : SavesScreen

    /**
     * The saves could not be listed, for what [notice] tells the player, who may try again;
     * [attempt] counts the tries again before it, so a try that fails again is a new failure, told again.
     */
    data class Failed(val notice: Notice, val attempt: Int = 0) : SavesScreen

    /**
     * The [saves] kept, none if there are none, shelved by adventure: each adventure's saves together, newest first,
     * the adventure with the newest save first; the scenes' [pictures] read so far, by where each is; the save the
     * player has [selected], to load or delete; the save the player is asked whether to throw away ([deleting]); the
     * save just thrown away, which the player is told of ([deleted]); why the last one could not be ([refusal]); and
     * whether a save is being thrown away now ([busy]), while no other is asked about.
     */
    data class Listed(
        val saves: List<SaveEntry>,
        val pictures: Map<PicturePath, ImageBitmap> = emptyMap(),
        val selected: SaveName? = null,
        val deleting: SaveEntry? = null,
        val deleted: SaveEntry? = null,
        val refusal: Notice? = null,
        val busy: Boolean = false,
    ) : SavesScreen
}
