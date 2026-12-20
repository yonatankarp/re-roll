package com.yonatankarp.reroll.yaml.install

import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.ManifestRead
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.extensionOf

private const val MANIFEST = "plugin.yaml"

/**
 * What the zip [listed] would install into the content folder, or why it installs nothing. A zip is either one plugin,
 * its files at the top or in one folder, as zipping a plugin's folder makes, or a book laid out as the content folder
 * is, its parts' folders at the top or in one folder: `adventures/<id>`, `rules/<id>`, `worlds/<id>`, `assets/<book>`
 * and `library/<book>`. The manifest's kind and id say where a plugin goes, never the zip's own folder names. [known]
 * is where each plugin the game has is, by its id, so a zip can neither replace one the game ships nor take one from
 * another folder. Finder's `__MACOSX` folder and every hidden name are passed over, and a `\` between folders, as some
 * zips of Windows write, is read as `/`.
 */
internal fun planInstall(listed: Listing.Read, known: Map<String, String>): Planned = try {
    Planned.Ready(Planner(listed, known).parts())
} catch (refused: Refusal) {
    Planned.Refused(refused.said)
}

// What stops a plan, told as the player reads it.
private class Refusal(val said: String) : Exception(said)

private class Planner(private val listed: Listing.Read, private val known: Map<String, String>) {
    // Each name as read, to the name in the zip it is read by.
    private val zipNames = listed.sizes.keys.associateBy { it.replace('\\', '/') }
    private val names = zipNames.keys.filter { !it.endsWith("/") && !isJunk(it) }

    private fun zipName(name: String): String = zipNames[name] ?: name

    fun parts(): List<Part> {
        if (names.isEmpty()) refuse("The zip is empty.")
        val top = names.first().substringBefore('/')
        val wrapped = PartFolder.named(top) == null &&
            names.all { it.substringBefore('/') == top && PartFolder.named(it.split('/').getOrNull(1)) != null }
        val book = wrapped || names.all { PartFolder.named(it.substringBefore('/')) != null }
        val parts = if (book) bookParts(if (wrapped) "$top/" else "") else listOf(pluginPart())
        var total = 0L
        for (part in parts) {
            if (!part.shared && PluginId.parse(part.name) == null) refuse("${part.where} isn't a folder name the game can install.")
            for ((entry, path) in part.files) {
                val badPath = '\u0000' in path || '\n' in path ||
                    (!part.shared && path.split('/').any { it == "" || it == "." || it == ".." })
                if (badPath) refuse("$entry isn't a path the game can install.")
                if (extensionOf(if (part.shared) part.name else path) !in part.folder.types) {
                    refuse("$entry isn't a file type ${part.folder.word}/ may hold.")
                }
                total += listed.sizes[entry] ?: 0
            }
            checkPlugin(part)
        }
        if (total > MOST_UNPACKED) refuse("The zip unpacks to more than 4 GB, which is too big.")
        return parts
    }

    // The parts of a book, its names read without the zip's own top folder, [prefix], if any.
    private fun bookParts(prefix: String): List<Part> {
        val parts = linkedMapOf<String, Pair<PartFolder, LinkedHashMap<String, String>>>()
        for (name in names) {
            val path = name.removePrefix(prefix)
            val pieces = path.split('/')
            val folder = PartFolder.named(pieces[0]) ?: refuse("$path isn't in a content folder.")
            val part = pieces.getOrElse(1) { "" }
            if (pieces.size <= 2 && path != GLOSSARY) refuse("$path is a stray file, outside any book's folder.")
            parts.getOrPut("${folder.word}/$part") { folder to linkedMapOf() }.second[zipName(name)] = pieces.drop(2).joinToString("/")
        }
        return parts.map { (where, found) -> Part(found.first, where.substringAfter('/'), found.second) }
    }

    // The one plugin a zip outside the content folders holds, in its own folder or at the top.
    private fun pluginPart(): Part {
        val manifests = names.filter { it == MANIFEST || it.endsWith("/$MANIFEST") }
        val manifest = manifests.firstOrNull() ?: refuse("The zip has no $MANIFEST, so it isn't a plugin.")
        if (manifests.size > 1) {
            refuse(
                "The zip holds ${manifests.size} plugins outside the content folders. Zip one plugin, or lay a book " +
                    "out as adventures/, rules/, assets/ and library/.",
            )
        }
        val prefix = manifest.removeSuffix(MANIFEST)
        if (prefix.split('/').size > 2) refuse("$manifest is too deep in the zip. Zip the plugin's own folder.")
        val (id, folder) = manifestOf(zipName(manifest), manifest)
        val files = linkedMapOf<String, String>()
        for (name in names) {
            if (!name.startsWith(prefix)) refuse("$name is outside the plugin's folder in the zip.")
            files[zipName(name)] = name.removePrefix(prefix)
        }
        return Part(folder, id.value, files)
    }

    // A plugin's part holds its manifest, which names it and the folder it goes in, and it is no plugin the game has elsewhere.
    private fun checkPlugin(part: Part) {
        if (part.folder.kind == null) return
        val manifest = part.files.entries.firstOrNull { it.value == MANIFEST }?.key
            ?: refuse("${part.where} has no $MANIFEST, so it isn't a plugin.")
        val (id, folder) = manifestOf(manifest, "${part.where}/$MANIFEST")
        if (id.value != part.name || folder != part.folder) refuse("${part.where}/$MANIFEST names ${folder.word}/$id.")
        val there = known[id.value]
        if (there != null && there.startsWith("plugins/")) {
            refuse("The game already ships a plugin called $id, so this one can't replace it.")
        }
        if (there != null && there != "books/${part.where}") refuse("You already have a plugin called $id, at $there.")
    }

    // The id a manifest names and the folder its kind goes in; [label] names it for the player.
    private fun manifestOf(entry: String, label: String): Pair<PluginId, PartFolder> {
        val text = listed.manifests[entry]?.toString(Charsets.UTF_8) ?: refuse("$label isn't valid YAML.")
        val yaml = when (val document = YamlDocument.of(text)) {
            is YamlDocument.Read -> document.yaml
            is YamlDocument.Unreadable -> refuse("$label isn't valid YAML.")
        }
        return when (val read = ManifestRead.of(yaml)) {
            is ManifestRead.Written -> read.manifest.id to PartFolder.of(read.kind)
            is ManifestRead.World -> read.id to PartFolder.Worlds
            is ManifestRead.Refused -> refuse("$label isn't a valid plugin manifest: ${read.flaws.joinToString("; ") { it.message }}")
        }
    }
}

private fun refuse(said: String): Nothing = throw Refusal(said)

// Finder adds __MACOSX/ and .DS_Store to a zip it makes, and a hidden name is never content.
private fun isJunk(name: String): Boolean =
    name.split('/').any { it == "__MACOSX" || (it.startsWith(".") && it != "." && it != "..") }
