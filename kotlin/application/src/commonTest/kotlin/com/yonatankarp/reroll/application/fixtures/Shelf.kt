package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * Content held in memory: the adventures on the shelf, in the order they were put there, each opening as it was
 * given. It counts how often its list is read and keeps every adventure asked for, in order.
 */
internal class Shelf(vararg adventures: Pair<PluginId, Opened>) : ContentSource {
    private val shelved = adventures.toMap()
    var listed = 0
        private set
    val opened = mutableListOf<PluginId>()

    override fun adventures(): List<PluginId> {
        listed++
        return shelved.keys.toList()
    }

    override fun open(adventure: PluginId): Opened {
        opened += adventure
        return shelved.getValue(adventure)
    }
}
