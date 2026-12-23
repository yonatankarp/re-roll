package com.yonatankarp.reroll.application.port.output

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** A plugin a store's package holds, by its [id], and the plugins it [requires], by theirs. */
data class IndexedPlugin(val id: PluginId, val requires: List<PluginId>)
