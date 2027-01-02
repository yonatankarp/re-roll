package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Found
import com.yonatankarp.reroll.yaml.system.Reads

/**
 * This read, where the content may write more shapes than the rules play: a value it would refuse is told whole as one
 * [piece] not played yet, its key's own name unless another is given, and read as nothing. An empty list or map writes
 * nothing to play, so it is not told.
 */
internal fun <T> Reads<T>.toldIfMisread(piece: String? = null): Reads<T> = { value, at, found ->
    val tried = Found()
    val read = this(value, at, tried)
    if (tried.flaws.isEmpty()) {
        found.notPlayed += tried.notPlayed
        found.refusing += tried.refusing
        read
    } else {
        val empty = (value as? Yaml.Sequence)?.items?.isEmpty() == true || (value as? Yaml.Mapping)?.entries?.isEmpty() == true
        if (!empty) found.notPlayed += NotPlayedYet(at, piece ?: at.substringAfterLast('.'))
        null
    }
}

/** This read, with a map of one of these [kinds] that it would refuse told whole by its kind ([toldIfMisread]). */
internal fun <T> Reads<T>.toldIfMisreadAs(vararg kinds: String): Reads<T> = { value, at, found ->
    val kind = ((value as? Yaml.Mapping)?.get("kind") as? Yaml.Text)?.text
    val reads = if (kind in kinds) toldIfMisread(kind) else this
    reads(value, at, found)
}
