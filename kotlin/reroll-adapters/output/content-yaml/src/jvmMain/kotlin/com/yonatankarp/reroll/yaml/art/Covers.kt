package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt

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

// The token picture of each monster the art indexes of [plugins] give one, by the monster's id: the last plugin to name it
// gives it, as the more specific (an adventure loads after the rules it requires), and in one index the first entry.
internal fun tokens(storage: Folders, plugins: List<Catalog.Plugin>): Map<ContentId, PicturePath> {
    val found = linkedMapOf<ContentId, PicturePath>()
    for (plugin in plugins.filter { ART_INDEX in it.files }.asReversed()) {
        for (entry in entriesOf(yamlAt(storage, "${plugin.root}/$ART_INDEX")).orEmpty()) {
            val monster = entry["monster"]?.text()?.let(ContentId::parse) ?: continue
            val picture = entry["file"]?.text()?.let { PicturePath.parse("${plugin.root}/assets/$it") } ?: continue
            found.putIfAbsent(monster, picture)
        }
    }
    return found
}
