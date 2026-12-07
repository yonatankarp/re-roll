package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** What the menu's shelf shows. */
sealed interface ShelfScreen {
    /** The adventures are still being listed. */
    data object Listing : ShelfScreen

    /** The [adventures] there are to play, in the order they were listed; none if there are none. */
    data class Listed(val adventures: List<PluginId>) : ShelfScreen
}
