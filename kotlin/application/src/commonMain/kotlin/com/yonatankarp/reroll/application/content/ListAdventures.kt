package com.yonatankarp.reroll.application.content

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** The adventures there are to play, listed by id. */
class ListAdventures(private val content: ContentSource) {
    operator fun invoke(): List<PluginId> = content.adventures().sortedBy { it.value }
}
