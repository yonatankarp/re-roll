package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.yamlText
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.readYaml

/**
 * Why D&D's own reader does not read [entry] as an entry of [folder], each flaw at its place; none where it does. The
 * entry is printed as its file prints it and read back, so the check is of the text as written.
 */
internal fun refusalsOf(folder: String, entry: Value): List<String> {
    val read = readYaml(yamlText(entry)) ?: return listOf("The entry can't be read as YAML.")
    return when (val decoded = DndFiles.entry(folder, read)) {
        is Decoded.Read -> emptyList()
        is Decoded.Refused -> decoded.flaws.map { it.message }
    }
}
