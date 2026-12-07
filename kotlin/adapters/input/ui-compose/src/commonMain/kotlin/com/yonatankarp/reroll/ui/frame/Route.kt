package com.yonatankarp.reroll.ui.frame

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlinx.serialization.Serializable

/** The screens the frame moves between, each a type the navigation library knows it by. */
@Serializable
sealed interface Route {
    /** The menu's shelf of adventures. */
    @Serializable
    data object Shelf : Route

    /**
     * The setup of a new run of the [adventure] picked on the shelf, its card carried in words, as a route carries what
     * it names, so the screen shows it at once.
     */
    @Serializable
    data class Setup(
        val adventure: String,
        val title: String,
        val blurb: String?,
        val levels: String?,
        val cover: String?,
    ) : Route {
        /** The card of the adventure being set up, as the shelf showed it. */
        val card: AdventureCard
            get() = AdventureCard(PluginId.of(adventure), title, blurb, levels, cover?.let(PicturePath::of))

        companion object {
            /** The setup of the adventure [card] names. */
            fun of(card: AdventureCard): Setup = Setup(card.id.value, card.title, card.blurb, card.levels, card.cover?.value)
        }
    }
}
