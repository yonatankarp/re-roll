package com.yonatankarp.reroll.kernel.plugin

import com.yonatankarp.reroll.kernel.PluginId

/** What a data plugin adds to the game. */
sealed interface PluginKind {
    class Rules(val system: SystemRequirement) : PluginKind

    /** [precedence]: plugins whose entries win over others of the same name in this adventure's runs, highest first. */
    class Adventure(val system: SystemRequirement, precedence: List<PluginId>) : PluginKind {
        val precedence: List<PluginId> = precedence.toList()
    }

    /** Lore that any system can load, so it names no system. */
    data object World : PluginKind
}
