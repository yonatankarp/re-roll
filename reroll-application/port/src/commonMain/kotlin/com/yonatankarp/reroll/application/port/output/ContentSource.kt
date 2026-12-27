package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Where the adventures there are to play, and the rules each is played under, are read from. */
interface ContentSource {
    /** Every adventure there is to play, each once, by its card, in no particular order. */
    fun adventures(): List<AdventureCard>

    /** The [adventure], set out ready to play, or why it cannot be. */
    fun open(adventure: PluginId): Opened

    /**
     * The id of every plugin there is to read, of every kind (adventures, rules, worlds), each once, whichever root it
     * is in and whether or not it can be played: what a store's packages are checked against, to tell which are here.
     */
    fun plugins(): Set<PluginId>

    /** The roots content is read from that are links to a folder outside it, and so are never read, in the order they are read in. */
    fun rootsOutside(): List<String>

    /** Lets go of what was read, so content changed since is read afresh; a source that keeps nothing has nothing to let go of. */
    fun forget() = Unit
}
