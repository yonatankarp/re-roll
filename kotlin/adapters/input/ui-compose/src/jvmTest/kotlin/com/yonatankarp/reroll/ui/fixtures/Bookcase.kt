package com.yonatankarp.reroll.ui.fixtures

import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Content held in memory: the adventures [shelved], in the order they were put there. None is opened yet. */
class Bookcase(private val shelved: List<PluginId>) : ContentSource {

    override fun adventures(): List<PluginId> = shelved

    override fun open(adventure: PluginId): Opened = error("The shelf lists adventures and opens none")
}
