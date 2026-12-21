package com.yonatankarp.reroll.yaml.art

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import com.yonatankarp.reroll.yaml.plugin.Folders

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
