package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys

/**
 * An entry of a kind the rules do not play: a map whose id and what it replaces are kept, and whose every other key is
 * left unread, since the whole entry is told as not played yet, by its kind.
 */
internal fun readUnplayed(item: Yaml): Decoded<UnplayedEntry> = Keys.entry(item) {
    val (id, replaces) = base()
    leaveTheRest()
    id?.let {
        tellWhole(it.kind)
        UnplayedEntry(it, replaces)
    }
}
