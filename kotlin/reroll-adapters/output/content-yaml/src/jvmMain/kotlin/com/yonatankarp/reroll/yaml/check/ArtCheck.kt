package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.art.CREDITS
import com.yonatankarp.reroll.yaml.art.Credits
import com.yonatankarp.reroll.yaml.art.entriesOf
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import com.yonatankarp.reroll.yaml.plugin.Folders

private const val ART_INDEX = "assets/index.json"
private const val ASSETS = "assets/"
private val PICTURE = Regex("""\.(png|jpe?g|webp|gif)$""", RegexOption.IGNORE_CASE)

/**
 * What is wrong with the pictures of a [plugin] that loaded, its run's [content] read: its art index names files it
 * holds, pictures, plugins among those [installed], scenes loaded and content loaded; each scene's art is a picture;
 * every picture an encounter names is there; and a shipped plugin credits each picture and sound it holds, and only
 * those, in its credits.
 */
internal fun artOf(storage: Folders, plugin: Catalog.Plugin, content: Content.Read<*, *, *, *, *>, installed: Set<String>): List<PackFinding> {
    val id = plugin.manifest.id
    val files = plugin.files.toSet()
    val found = mutableListOf<PackFinding>()
    if (ART_INDEX in files) found += indexed(storage, plugin, content, installed)
    if (plugin.folder == KindFolder.Adventures) {
        for (scene in yamlAt(storage, "${plugin.root}/scenes.yaml")?.sequence().orEmpty().mapNotNull { it.mapping() }) {
            val art = scene["art"]?.text() ?: continue
            if (!PICTURE.containsMatchIn(art)) found += PackFinding.SceneArtNotAPicture(id, "${plugin.root}/$art", scene["id"]?.text().orEmpty())
        }
        val named = linkedSetOf<String>()
        yamlAt(storage, "${plugin.root}/encounters.yaml")?.let { collect(it, named) }
        found += named.filter { it !in files }.map { PackFinding.EncounterPictureMissing(id, "${plugin.root}/$it") }
    }
    if (yamlAt(storage, "${plugin.root}/plugin.yaml")?.mapping()?.get("distribution")?.text() == "shipped") {
        found += credits(storage, plugin, files)
    }
    return found
}

// What is wrong with the entries of the plugin's art index.
private fun indexed(storage: Folders, plugin: Catalog.Plugin, content: Content.Read<*, *, *, *, *>, installed: Set<String>): List<PackFinding> {
    val id = plugin.manifest.id
    val file = "${plugin.root}/$ART_INDEX"
    val entries = entriesOf(yamlAt(storage, file)) ?: return listOf(PackFinding.IndexNotAList(id, file))
    return entries.flatMap { entry ->
        val picture = requireNotNull(entry["file"]?.text())
        val found = mutableListOf<PackFinding>()
        if ("$ASSETS$picture" !in plugin.files) found += PackFinding.NoSuchPicture(id, file, picture)
        else if (!PICTURE.containsMatchIn(picture)) found += PackFinding.NotAPicture(id, file, picture)
        for (covered in names(entry["cover"])) if (covered !in installed) found += PackFinding.CoverOfNoPlugin(id, file, picture, covered)
        for (chapter in names(entry["chapter"])) {
            val parts = chapter.split(":")
            val scenes = PluginId.parse(parts[0])?.let { content.adventures[it] }?.sceneIds.orEmpty()
            if (scenes.none { "$it" == parts.getOrNull(1) }) found += PackFinding.ChapterOfNoScene(id, file, picture, chapter)
        }
        for (shown in listOfNotNull(entry["monster"]?.text()) + names(entry["items"])) {
            if (ContentId.parse(shown)?.let { content.library.entry(it) } == null) found += PackFinding.NotLoadedContent(id, file, picture, shown)
        }
        found
    }
}

private fun names(list: Yaml?): List<String> = list?.sequence().orEmpty().mapNotNull { it.text() }

// Every text under [value] that names a file of the plugin's pictures, whatever the key it is written under.
private fun collect(value: Yaml, into: MutableSet<String>) {
    when (value) {
        is Yaml.Text -> if (value.text.startsWith(ASSETS)) into += value.text
        is Yaml.Mapping -> value.entries.forEach { collect(it.second, into) }
        is Yaml.Sequence -> value.items.forEach { collect(it, into) }
        is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> Unit
    }
}

// What is wrong with how a shipped plugin credits the pictures and sounds it holds.
private fun credits(storage: Folders, plugin: Catalog.Plugin, files: Set<String>): List<PackFinding> {
    val id = plugin.manifest.id
    val media = plugin.files.filter { it.startsWith(ASSETS) && it != ART_INDEX && it != CREDITS }
    if (media.isEmpty()) return emptyList()
    val file = "${plugin.root}/$CREDITS"
    val found = mutableListOf<PackFinding>()
    val credited = if (CREDITS !in files) emptySet() else when (val read = Credits.of(yamlAt(storage, file))) {
        is Credits.Malformed -> emptySet<String>().also { found += PackFinding.CreditsMalformed(id, file, read.at, read.problem) }
        is Credits.Read -> read.credits.map { "$ASSETS${it.file}" }.toSet()
    }
    found += media.filter { it !in credited }.map { PackFinding.Uncredited(id, "${plugin.root}/$it") }
    found += credited.filter { it !in files }.map { PackFinding.CreditedNotThere(id, file, it) }
    return found
}
