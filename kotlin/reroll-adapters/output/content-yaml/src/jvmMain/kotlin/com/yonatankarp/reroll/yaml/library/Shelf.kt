package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import java.nio.file.LinkOption
import java.nio.file.Path
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.relativeTo
import kotlin.io.path.walk

/** The kind of plugin each folder of a root holds, in the order a root's folders are read. */
private val KIND_FOLDERS = listOf("rules" to "rules", "adventures" to "adventure", "worlds" to "world")

/**
 * A plugin as coverage reads it: its [id], its [kind] (`rules`, `adventure` or `world`), at [root], the rule system its
 * manifest names ([system], null for a world plugin's), the [edition] it writes, the plugins it [requires], and every
 * file it holds, named from its own folder, in code-point order.
 */
class ShelvedPlugin(
    val id: String,
    val kind: String,
    val root: String,
    val system: String?,
    val edition: String?,
    requires: List<String>,
    files: List<String>,
) {
    val requires: List<String> = requires.toList()
    val files: List<String> = files.toList()
}

/**
 * The plugins under the [roots] of [storage], world plugins among them: root by root, in each its rules, adventures and
 * worlds, each in the order of its files' paths (so `a-b` before `a`); a folder whose manifest names another id or kind is left out, and so is a later copy of an id.
 */
fun shelf(storage: Folders, roots: List<String>): List<ShelvedPlugin> {
    val found = linkedMapOf<String, ShelvedPlugin>()
    for (root in roots) {
        for ((folder, kind) in KIND_FOLDERS) {
            val (place, inside) = storage.locate("$root/$folder")
            if (!place.isDirectory() || !place.toRealPath().startsWith(inside.toRealPath())) continue
            for (plugin in place.listDirectoryEntries().filter { it.isDirectory() }.sortedBy { "${it.name}/" }) {
                val at = "$root/$folder/${plugin.name}"
                val manifest = yamlAt(storage, "$at/plugin.yaml")?.mapping() ?: continue
                val id = manifest["id"]?.text()
                if (id != plugin.name || manifest["kind"]?.text() != kind || id in found) continue
                val requires = manifest["requires"]?.sequence().orEmpty().mapNotNull { it.mapping()?.get("plugin")?.text() }
                val system = manifest["system"]?.text()?.substringBefore('@')
                found[id] = ShelvedPlugin(id, kind, at, system, manifest["edition"]?.text(), requires, filesOf(plugin))
            }
        }
    }
    return found.values.toList()
}

// Every file under the plugin's folder, links neither followed nor kept, by its path from the folder.
private fun filesOf(folder: Path): List<String> =
    folder.walk().filter { it.isRegularFile(LinkOption.NOFOLLOW_LINKS) && it.name != ".DS_Store" }.map { it.relativeTo(folder).invariantSeparatorsPathString }.sorted().toList()
