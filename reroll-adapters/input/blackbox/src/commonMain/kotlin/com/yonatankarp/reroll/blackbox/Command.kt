package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** What a player tells the game, as a black-box case writes it. A case's first command is always its start. */
sealed interface Command {
    /**
     * A run of [adventure] from the seed [seed] names, with the options [settings] choose for its rule system's
     * settings, each by the setting's id, all as written.
     */
    class Start(val adventure: PluginId, val seed: String, settings: Map<String, String>) : Command {
        val settings: Map<String, String> = settings.toMap()
    }

    /** The choice on screen that [pick] names. */
    data class Choose(val pick: Pick) : Command

    /** The options [ids] answered one after another, each one of the choices on screen when its turn comes. */
    class Act(ids: List<String>) : Command {
        val ids: List<String> = ids.toList()

        init {
            require(this.ids.isNotEmpty()) { "An act answers at least one option" }
        }
    }

    /** The run saved under [name], among its adventure's saves. */
    data class Save(val name: String) : Command

    /** The run of this adventure saved under [name] taken up again. */
    data class Load(val name: String) : Command

    /** This adventure started afresh, with the start's settings, from the seed [seed] names. */
    data class Restart(val seed: String) : Command

    /** The saves listed. */
    data object ListSaves : Command

    /** The save of this adventure under [name] deleted. */
    data class Delete(val name: String) : Command
}
