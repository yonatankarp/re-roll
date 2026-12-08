package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.kernel.plugin.PluginId

// The books whose entries win when books print the same name, highest first.
private val LEADING_BOOKS = listOf("phb", "monster-manual", "dmg").map(PluginId::of)

private val SRD = PluginId.of("srd52")

/**
 * Where [plugin]'s entries rank when entries of plugins share a name, lower first: the Player's Handbook, then the
 * Monster Manual, then the Dungeon Master's Guide, then every other plugin alike, and the SRD last.
 */
fun precedence(plugin: PluginId): Int = when (plugin) {
    SRD -> LEADING_BOOKS.size + 1
    in LEADING_BOOKS -> LEADING_BOOKS.indexOf(plugin)
    else -> LEADING_BOOKS.size
}
