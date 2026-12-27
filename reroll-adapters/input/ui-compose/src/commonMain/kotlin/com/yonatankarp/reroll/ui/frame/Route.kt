package com.yonatankarp.reroll.ui.frame

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlinx.serialization.Serializable

/** The screens the frame moves between, each a type the navigation library knows it by. */
@Serializable
sealed interface Route {
    /** The menu's shelf of adventures. */
    @Serializable
    data object Shelf : Route

    /** The saved games, to load one or throw one away. */
    @Serializable
    data object Saves : Route

    /** The Store: the stores the player added, what each offers, and a store added or removed. */
    @Serializable
    data object Store : Route

    /** The book library, its books and their sections, with the rulings beside a section. */
    @Serializable
    data object Library : Route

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

    /**
     * A run begun from the setup of the [adventure], its card carried in words as the setup's is, with the option
     * chosen for each of its rule system's settings: the [settings] by their ids, and at the same place in [options]
     * the option chosen for each. A route carries words and lists of words, never a map.
     */
    @Serializable
    data class Play(
        val adventure: String,
        val title: String,
        val blurb: String?,
        val levels: String?,
        val cover: String?,
        val settings: List<String>,
        val options: List<String>,
    ) : Route {
        init {
            require(settings.size == options.size) { "Each setting has its option" }
        }

        /** The card of the adventure being played, as the setup showed it. */
        val card: AdventureCard get() = Setup(adventure, title, blurb, levels, cover).card

        /** The options chosen, by the settings they were chosen for. */
        val chosen: Map<SystemSetting.Id, Option.Id>
            get() = settings.zip(options).associate { (setting, option) -> SystemSetting.Id(setting) to Option.Id(option) }

        companion object {
            /** A run of the adventure [setup] holds, with the options [chosen]. */
            fun of(setup: Setup, chosen: Map<SystemSetting.Id, Option.Id>): Play = Play(
                setup.adventure, setup.title, setup.blurb, setup.levels, setup.cover,
                chosen.keys.map { it.value }, chosen.values.map { it.value },
            )
        }
    }

    /**
     * A run of the [adventure] taken up again from the save kept under [save] among its saves, the adventure's card
     * carried in words as the setup's is.
     */
    @Serializable
    data class Load(
        val adventure: String,
        val title: String,
        val blurb: String?,
        val levels: String?,
        val cover: String?,
        val save: String,
    ) : Route {
        /** The card of the adventure the save is of, as the list of saves showed it. */
        val card: AdventureCard get() = Setup(adventure, title, blurb, levels, cover).card

        /** The name the save is kept under. */
        val name: SaveName get() = SaveName(PluginId.of(adventure), save)

        companion object {
            /** The save kept under [name], of the adventure [card] shows. */
            fun of(card: AdventureCard, name: SaveName): Load =
                Load(card.id.value, card.title, card.blurb, card.levels, card.cover?.value, name.name)
        }
    }
}
