package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Where the adventures there are to play, and the rules each is played under, are read from. */
interface ContentSource {
    /** Every adventure there is to play, each once, in no particular order. */
    fun adventures(): List<PluginId>

    /** The [adventure], set out ready to play, or why it cannot be. */
    fun open(adventure: PluginId): Opened
}
