package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument

/**
 * A book's section ids as its library was last saved, each without the book: every heading's id in reading order
 * ([ids]), and where each id an earlier save had is now ([aliases]). An id whose file moved and kept its anchor needs no
 * alias of its own: its file's alias leads to it.
 */
class SectionIds(ids: List<String>, aliases: Map<String, String>) {
    val ids: List<String> = ids.toList()
    val aliases: Map<String, String> = aliases.toMap()
    private val present = this.ids.toSet()

    /** Where [id] is now: itself while a heading has it, else its alias, else its file's alias with its anchor, or null. */
    fun resolve(id: String): String? {
        if (id in present) return id
        aliases[id]?.let { return it }
        val file = aliases[id.substringBefore('#')]?.takeIf { '#' in id } ?: return null
        return "$file#${id.substringAfter('#')}".takeIf { it in present }
    }

    companion object {
        /** The record's file name in a book's library folder. */
        const val FILE = "ids.json"

        /** The record written in [text], or null where it is none. */
        fun of(text: String): SectionIds? {
            val root = (YamlDocument.of(text) as? YamlDocument.Read)?.yaml as? Yaml.Mapping ?: return null
            val ids = (root["ids"] as? Yaml.Sequence)?.items?.map { (it as? Yaml.Text)?.text ?: return null } ?: return null
            val aliases = (root["aliases"] as? Yaml.Mapping)?.entries?.map { (from, to) -> from to ((to as? Yaml.Text)?.text ?: return null) }
                ?: return null
            return SectionIds(ids, aliases.toMap())
        }
    }
}
