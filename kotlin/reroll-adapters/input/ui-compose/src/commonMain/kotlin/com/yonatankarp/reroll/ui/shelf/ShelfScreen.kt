package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.frame.Notice

/** The most adventures the shelf shows with no filter: a handful. */
private const val HANDFUL = 5

/** What the menu's shelf shows. */
sealed interface ShelfScreen {
    /** The adventures are still being listed. */
    data object Listing : ShelfScreen

    /**
     * The adventures or the saves could not be read, for what [notice] tells the player, who may try again;
     * [attempt] counts the tries again before it, so a try that fails again is a new failure, told again.
     */
    data class Failed(val notice: Notice, val attempt: Int = 0) : ShelfScreen

    /**
     * The [adventures] there are to play, in the order they were listed, none if there are none; the [covers] read so
     * far, by adventure; the [filter] the player has typed; the [saves] kept, newest first, as last listed; the
     * newest of them that can be played on, to continue ([continuing]); a notice for each folder of adventures
     * that is a link elsewhere and so is never read ([unread]); and, where the game has a content folder, where
     * installing in it stands ([install]).
     */
    data class Listed(
        val adventures: List<AdventureCard>,
        val covers: Map<PluginId, ImageBitmap> = emptyMap(),
        val filter: String = "",
        val saves: List<ListedSave> = emptyList(),
        val continuing: Continuing? = null,
        val unread: List<Notice> = emptyList(),
        val install: Install? = null,
    ) : ShelfScreen {
        /** Whether the shelf offers a filter: only past a handful of adventures, where one helps. */
        val filterable: Boolean get() = adventures.size > HANDFUL

        /** The filter as it is matched, without the spaces around it. */
        val wanted: String get() = filter.trim()

        /** The adventures whose title holds what the filter wants, in any case; all of them when it wants nothing. */
        val shown: List<AdventureCard> get() = adventures.filter { it.title.contains(wanted, ignoreCase = true) }
    }

    /**
     * The newest save that can be played on, kept with a card, of a story that has not ended, as Continue shows it:
     * the [save], who it shows and where its story stands ([where], none when it shows neither), how long ago it
     * was kept, or the date from a week on ([kept]), and its scene's [painting] once read, none until then or where it
     * has none.
     */
    data class Continuing(val save: ListedSave.Kept, val where: String?, val kept: String, val painting: ImageBitmap? = null)

    /** Where installing in the content folder stands: its two buttons offered, and what came of the last press. */
    sealed interface Install {
        /** Nothing is being done, and nothing is told. */
        data object Offered : Install

        /** A zip is being picked or installed, so neither button takes a press. */
        data object Working : Install

        /** A zip was installed, as [said] tells the player. */
        data class Installed(val said: String) : Install

        /** The folder could not be shown or a zip installed, for what [notice] tells the player. */
        data class Failed(val notice: Notice) : Install
    }
}
