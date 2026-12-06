package com.yonatankarp.reroll.kernel.content

import com.yonatankarp.reroll.kernel.plugin.PluginId

/** How content refers to content: `plugin:kind/name`. */
data class ContentId(val plugin: PluginId, val kind: String, val name: String) {
    init {
        require(KIND.matches(kind)) { "Not a content kind: $kind" }
        require(NAME.matches(name)) { "Not a content name: $name" }
    }

    override fun toString(): String = "$plugin:$kind/$name"

    companion object {
        internal val KIND = Regex("[a-z][a-z-]*")
        private val NAME = Regex("[a-z0-9][a-z0-9-]*")

        fun parse(text: String): ContentId? {
            val plugin = PluginId.parse(text.substringBefore(':')) ?: return null
            val rest = text.substringAfter(':', "")
            val kind = rest.substringBefore('/')
            val name = rest.substringAfter('/', "")
            return if (KIND.matches(kind) && NAME.matches(name)) ContentId(plugin, kind, name) else null
        }
    }
}
