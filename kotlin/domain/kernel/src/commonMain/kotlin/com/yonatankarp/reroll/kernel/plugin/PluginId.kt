package com.yonatankarp.reroll.kernel.plugin

import kotlin.jvm.JvmInline

@JvmInline
value class PluginId private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val PATTERN = Regex("[a-z0-9][a-z0-9.-]*")

        fun parse(text: String): PluginId? = if (PATTERN.matches(text)) PluginId(text) else null

        /** For an id written in code, where a bad one is a programming error. */
        fun of(text: String): PluginId = requireNotNull(parse(text)) { "Not a plugin id: $text" }
    }
}
