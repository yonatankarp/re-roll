package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.DndFiles
import com.yonatankarp.reroll.importer.draft.HtmlParser
import com.yonatankarp.reroll.importer.draft.ImportSystem
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.yamlText
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.readYaml

/**
 * D&D 5.5e to the importer. An entry is accepted where D&D's own reader reads it as an entry of its folder: it is
 * printed as its file prints it and read back, so the check is of the text as written. Its page parsers come with the
 * slices that port them.
 */
object DndImportSystem : ImportSystem {
    override val id = "dnd5.5e"

    override val parsers: Map<String, HtmlParser> = emptyMap()

    override fun accepts(folder: String, entry: Value): Boolean {
        val read = readYaml(yamlText(entry)) ?: return false
        return when (DndFiles.entry(folder, read)) {
            is Decoded.Read -> true
            is Decoded.Refused -> false
        }
    }
}
