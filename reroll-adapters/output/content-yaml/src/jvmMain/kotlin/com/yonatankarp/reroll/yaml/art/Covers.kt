package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.Likeness
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.trueOrFalse
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

private const val ART_INDEX = "assets/index.json"

/**
 * The cover of each plugin, by its id, from the art indexes of [catalog]'s plugins in [storage]: each plugin's own
 * `assets/index.json`, in the order the scan met them, rules before adventures. The first picture an index names as a
 * plugin's cover keeps it, and only a picture is a cover. The index is read as YAML, which takes every JSON index and
 * also one written in YAML's own looser ways.
 */
internal fun covers(storage: Folders, catalog: Catalog): Map<String, PicturePath> {
    val found = linkedMapOf<String, PicturePath>()
    for (plugin in catalog.plugins.filter { ART_INDEX in it.files }) {
        val index = yamlAt(storage, "${plugin.root}/$ART_INDEX") ?: continue
        for ((covered, file) in coversIn(index)) {
            val picture = PicturePath.parse("${plugin.root}/assets/$file") ?: continue
            found.putIfAbsent(covered, picture)
        }
    }
    return found
}

// The chapters the art indexes of [plugins] give a picture, each `<adventure>:<scene>`; the first to name one gives it.
internal fun chapters(storage: Folders, plugins: List<Catalog.Plugin>): Map<String, PicturePath> {
    val found = linkedMapOf<String, PicturePath>()
    for (plugin in plugins.filter { ART_INDEX in it.files }) {
        for (entry in entriesOf(yamlAt(storage, "${plugin.root}/$ART_INDEX")).orEmpty()) {
            val picture = entry["file"]?.text()?.let { PicturePath.parse("${plugin.root}/assets/$it") } ?: continue
            for (chapter in entry["chapter"]?.sequence().orEmpty()) chapter.text()?.let { found.putIfAbsent(it, picture) }
        }
    }
    return found
}

// The token picture of each monster the art indexes of [plugins] give one, with the face its entry gives in it, by the
// monster's id: the last plugin to name it gives it, as the more specific (an adventure loads after the rules it
// requires), and in one index the first entry; then the books' own indexes under the plugins' roots, for a monster no
// plugin draws.
internal fun tokens(storage: Folders, plugins: List<Catalog.Plugin>): Map<ContentId, Likeness> =
    drawn(storage, plugins) { entry -> listOfNotNull(entry["monster"]?.text()) }

// Those the own art index of the [adventure] played lists as showing no picture borrowed from their monster, as written.
internal fun borrowingNone(storage: Folders, adventure: Catalog.Plugin): Set<String> =
    if (ART_INDEX in adventure.files) borrowingNone(yamlAt(storage, "${adventure.root}/$ART_INDEX")).toSet() else emptySet()

// The picture of each person, an adventure's npc or a pregen, that the art indexes of [plugins] and then the books'
// own give in an entry's `people`, by the person's id, as [tokens] orders them.
internal fun people(storage: Folders, plugins: List<Catalog.Plugin>): Map<ContentId, Likeness> =
    drawn(storage, plugins) { entry -> entry["people"]?.sequence().orEmpty().mapNotNull { it.text() } }

// The picture of each id that [named] reads off an entry, from the art indexes of [plugins], the last first, and then
// from the books' indexes under the plugins' roots; the first to name an id keeps it.
private fun drawn(storage: Folders, plugins: List<Catalog.Plugin>, named: (Yaml.Mapping) -> List<String>): Map<ContentId, Likeness> {
    val found = linkedMapOf<ContentId, Likeness>()
    for ((picture, entry) in pictured(storage, plugins)) {
        for (id in named(entry)) ContentId.parse(id)?.let { found.putIfAbsent(it, picture) }
    }
    return found
}

// The pictures the art indexes of [plugins] show heroes of a class by, as [drawn] reads the indexes: each entry that
// names a class, with the classes and species it names and whether it is its class's own (`primary: true`).
internal fun classPictures(storage: Folders, plugins: List<Catalog.Plugin>): ClassPictures =
    ClassPictures(
        pictured(storage, plugins).mapNotNull { (picture, entry) ->
            val classes = idsIn(entry["classes"]).takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            ClassPictures.Picture(picture, classes, idsIn(entry["species"]), entry["primary"]?.trueOrFalse() == true)
        },
    )

private fun idsIn(names: Yaml?): Set<ContentId> = names?.sequence().orEmpty().mapNotNull { it.text()?.let(ContentId::parse) }.toSet()

// Each entry of the art indexes of [plugins], the last first, then of the books' indexes under the plugins' roots, in
// the order written, with its picture and the face it gives in it.
private fun pictured(storage: Folders, plugins: List<Catalog.Plugin>): List<Pair<Likeness, Yaml.Mapping>> {
    val indexes = plugins.filter { ART_INDEX in it.files }.asReversed().map { "${it.root}/$ART_INDEX" } +
        bookIndexes(storage, plugins.map { it.root.substringBefore('/') }.distinct())
    return indexes.flatMap { index ->
        val folder = index.substringBeforeLast('/')
        entriesOf(yamlAt(storage, index)).orEmpty().mapNotNull { entry ->
            entry["file"]?.text()?.let { PicturePath.parse("$folder/$it") }?.let { Likeness(it, faceIn(entry)) to entry }
        }
    }
}

/**
 * The books' own art indexes under the [roots] of [storage], each `<root>/assets/<book>/index.json` by its path, root
 * by root and book by book in name order: the books keep their pictures outside every plugin.
 */
internal fun bookIndexes(storage: Folders, roots: List<String>): List<String> = roots.flatMap { root ->
    val (folder, inside) = storage.locate("$root/assets")
    if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return@flatMap emptyList()
    folder.listDirectoryEntries().filter { it.resolve("index.json").isRegularFile() }.map { it.name }.sorted()
        .map { "$root/assets/$it/index.json" }
}
