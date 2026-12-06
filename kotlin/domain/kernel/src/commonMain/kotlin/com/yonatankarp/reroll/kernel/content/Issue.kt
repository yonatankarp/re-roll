package com.yonatankarp.reroll.kernel.content

import com.yonatankarp.reroll.kernel.plugin.PluginId

/**
 * A problem found in a plugin's content, for whoever wrote it to fix.
 *
 * [plugin] is text, not a [PluginId]: a problem is reported under a folder's name before that name is known to be
 * a valid id, and under "run" when it belongs to no one plugin.
 */
data class Issue(val plugin: String, val file: String?, val message: String) {
    override fun toString(): String = if (file.isNullOrEmpty()) "[$plugin] $message" else "[$plugin] $file: $message"
}
