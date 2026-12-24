package com.yonatankarp.reroll.application.fixtures

import com.yonatankarp.reroll.application.port.output.IndexedPlugin
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** A plugin a store's package holds, [id], requiring the plugins [requires]. */
internal fun aPlugin(id: String, vararg requires: String) = IndexedPlugin(PluginId.of(id), requires.map(PluginId::of))
