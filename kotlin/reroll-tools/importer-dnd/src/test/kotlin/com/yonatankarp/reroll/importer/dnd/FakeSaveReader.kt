package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value

/**
 * A save reader that answers from a list of saves, each given for any text holding its words: the first whose words
 * the text holds tells what it leaves out and gives its read, or nothing where its read is null. A text holding none
 * of them reads as nothing.
 */
class FakeSaveReader(private val saves: List<Value.Mapping>) : SaveReader {
    override fun read(text: String, left: MutableList<String>): ParsedAction? {
        val save = saves.firstOrNull { (it["contains"] as? Value.Text)?.text.orEmpty() in text } ?: return null
        (save["left"] as? Value.Sequence)?.items.orEmpty().forEach { reason -> (reason as? Value.Text)?.let { left += it.text } }
        val read = save["result"] as? Value.Mapping ?: return null
        val resolution = read["resolution"] as? Value.Mapping ?: return null
        return ParsedAction(read["targeting"] ?: Value.Null, resolution)
    }
}
