package com.yonatankarp.reroll.application.port.input.content

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** The adventures there are to play, listed by id. */
interface ListAdventures {
    operator fun invoke(): List<PluginId>
}
