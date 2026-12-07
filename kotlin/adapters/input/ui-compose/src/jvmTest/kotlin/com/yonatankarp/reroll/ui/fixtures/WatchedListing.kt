package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** A listing of [adventures] that keeps the name of each thread it was asked on, in order. */
class WatchedListing(private vararg val adventures: String) : ListAdventures {
    val askedOn = mutableListOf<String>()

    override fun invoke(): List<PluginId> {
        // A thread's name, without the coroutine a debugging run adds to it.
        askedOn += Thread.currentThread().name.substringBefore(" @")
        return adventures.map(PluginId::of)
    }
}
