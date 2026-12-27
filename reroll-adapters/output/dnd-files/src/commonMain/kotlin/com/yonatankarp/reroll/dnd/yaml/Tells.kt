package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * Whether reading [block] told any piece of this map as not played yet. A spell plays without a piece told beside what
 * it does, as a rider on a hit, but not without one told in what it does, which this tells apart.
 */
internal fun Keys.tells(block: Keys.() -> Unit): Boolean {
    val before = told
    block()
    return told != before
}

/** Each item of a list as [item] reads it, or nothing when any of them reads as nothing, as one not played does. */
internal fun <T> every(item: Reads<T>): Reads<List<T>> = { value, at, found ->
    val written = when (value) {
        is Yaml.Sequence -> value.items.size
        null, is Yaml.Mapping, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    Values.list(item)(value, at, found)?.takeIf { it.size == written }
}
