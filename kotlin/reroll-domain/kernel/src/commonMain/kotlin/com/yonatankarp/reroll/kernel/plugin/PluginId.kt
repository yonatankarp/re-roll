package com.yonatankarp.reroll.kernel.plugin

import kotlin.jvm.JvmInline

/**
 * A plugin's id: lower case letters, digits, dots and dashes, beginning with a letter or a digit. It names the
 * plugin's folder of saves on every system, so it never ends in a dot nor is a name Windows keeps for a device, with
 * or without an extension (`con`, `nul.x`).
 */
@JvmInline
value class PluginId private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        private val PATTERN = Regex("[a-z0-9][a-z0-9.-]*")
        private val DEVICE = Regex("(con|prn|aux|nul|com[0-9]|lpt[0-9])(\\..*)?")

        fun parse(text: String): PluginId? =
            if (PATTERN.matches(text) && !text.endsWith('.') && !DEVICE.matches(text)) PluginId(text) else null

        /** For an id written in code, where a bad one is a programming error. */
        fun of(text: String): PluginId = requireNotNull(parse(text)) { "Not a plugin id: $text" }
    }
}
