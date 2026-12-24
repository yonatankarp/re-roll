package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** The packages to install for one asked for, in order, or the plugin none of the player's stores has. */
internal sealed interface InstallOrder {
    /** The [steps] to take, each package once, each after those giving it what it needs, the one asked for last. */
    data class Steps(val steps: List<InstallStep>) : InstallOrder

    /** The package titled [title] needs [plugin], which the game lacks and no store holds. */
    data class Missing(val title: String, val plugin: PluginId) : InstallOrder
}
