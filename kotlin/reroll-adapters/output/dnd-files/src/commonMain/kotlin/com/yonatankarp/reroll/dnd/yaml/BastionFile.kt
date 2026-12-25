package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A Bastion's special facility or event, which nothing plays yet: its name, whether it is a facility or an event, the
 * level a facility comes at, its prerequisite, the order its hirelings carry out and its text, checked, and kept by its
 * id.
 */
internal fun readBastion(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces, library) = base()
    val name = required("name", Values.words)
    val type = required("type", Values.oneOf(listOf("facility", "event").associateWith { }))
    optional("level", Values.whole(least = 1))
    optional("prerequisite", Values.text)
    optional("order", Values.text)
    val text = required("text", Values.words)
    if (id != null && name != null && type != null && text != null) UnplayedEntry(id, replaces, library) else null
}
