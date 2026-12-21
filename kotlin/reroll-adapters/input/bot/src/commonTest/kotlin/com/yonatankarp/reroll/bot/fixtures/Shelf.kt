package com.yonatankarp.reroll.bot.fixtures

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** Lists the adventures [ids], in the order given, each titled by its id. */
internal class Shelf(private val ids: List<String>) : ListAdventures {
    override fun invoke(): List<AdventureCard> = ids.map { AdventureCard(PluginId.of(it), it, null, null, null) }

    override fun rootsOutside(): List<String> = emptyList()
}
