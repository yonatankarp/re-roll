package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * What an entry of a glossary's shape writes beside its id: its name, the book it is from, its page and its text, each
 * checked and not kept; true when the name, book and text are written as they must be.
 */
internal fun Keys.glossary(): Boolean {
    val name = required("name", Values.words)
    val source = required("source", Values.words)
    optional("page", Values.whole(least = 1))
    val text = required("text", Values.text)
    return name != null && source != null && text != null
}

/**
 * An entry of a glossary's shape the rules do not read, as a rules term, a curse or a downtime activity, with the ids of
 * what it lists under each of [lists], as a monster family's `members`: checked, and kept by its id.
 */
internal fun readGlossaryEntry(item: Yaml, vararg lists: String): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val written = glossary()
    lists.forEach { optional(it, Values.list(Values.contentId)) }
    if (id != null && written) UnplayedEntry(id, replaces, library) else null
}
