package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Lists the adventures [ids], in the order given. */
internal class Shelf(private val ids: List<String>) : ListAdventures {
    override fun invoke(): List<PluginId> = ids.map(PluginId::of)
}
