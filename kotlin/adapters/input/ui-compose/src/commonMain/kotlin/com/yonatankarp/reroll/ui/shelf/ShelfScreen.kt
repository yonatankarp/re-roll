package com.yonatankarp.reroll.ui.shelf

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** The most adventures the shelf shows with no filter: a handful. */
private const val HANDFUL = 5

/** What the menu's shelf shows. */
sealed interface ShelfScreen {
    /** The adventures are still being listed. */
    data object Listing : ShelfScreen

    /**
     * The [adventures] there are to play, in the order they were listed, none if there are none; the [covers] read so
     * far, by adventure; and the [filter] the player has typed.
     */
    data class Listed(
        val adventures: List<AdventureCard>,
        val covers: Map<PluginId, ImageBitmap> = emptyMap(),
        val filter: String = "",
    ) : ShelfScreen {
        /** Whether the shelf offers a filter: only past a handful of adventures, where one helps. */
        val filterable: Boolean get() = adventures.size > HANDFUL

        /** The filter as it is matched, without the spaces around it. */
        val wanted: String get() = filter.trim()

        /** The adventures whose title holds what the filter wants, in any case; all of them when it wants nothing. */
        val shown: List<AdventureCard> get() = adventures.filter { it.title.contains(wanted, ignoreCase = true) }
    }
}
