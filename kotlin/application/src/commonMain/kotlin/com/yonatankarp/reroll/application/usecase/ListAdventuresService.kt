package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.port.input.content.ListAdventures
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.kernel.plugin.PluginId

/** [ListAdventures] over [content]: what it has, in the order of their ids. */
class ListAdventuresService(private val content: ContentSource) : ListAdventures {
    override operator fun invoke(): List<PluginId> = content.adventures().sortedBy { it.value }
}
