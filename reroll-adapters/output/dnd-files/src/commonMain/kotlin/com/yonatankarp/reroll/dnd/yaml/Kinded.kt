package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.system.Keys
import com.yonatankarp.reroll.yaml.system.Reads
import com.yonatankarp.reroll.yaml.system.Values

/**
 * A map whose `kind` says what else it holds: one of [played], read by its keys, or one of [unplayed], which the content
 * knows of and the rules do not play yet, told as a piece not played and read as nothing, its keys unchecked. A
 * played kind may read as nothing too, where a key of it is not played yet and has been told.
 */
internal fun <T> kinded(played: Map<String, Keys.() -> T?>, unplayed: Set<String>): Reads<T> = { value, at, found ->
    val kind = when (value) {
        is Yaml.Mapping -> value["kind"]
        null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    val word = when (kind) {
        is Yaml.Text -> kind.text
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }
    val keys = word?.let(played::get)
    when {
        value !is Yaml.Mapping -> Keys.map<T> { null }(value, at, found)
        keys != null -> Keys.map {
            required("kind", Values.text)
            keys()
        }(value, at, found)
        word != null && word in unplayed -> null.also { found.notPlayed += NotPlayedYet(at, word) }
        else -> null.also { found.flaws += Flaw(placeOf(at, "kind"), Problem.NoSuchKind((played.keys + unplayed).toList())) }
    }
}

/**
 * Whether a played [kind] is written in the shape its reader plays: every key of [needs] written, no key but those,
 * [may] and `kind`, and [shaped] as the reader also asks. Any other shape is a piece not played yet, never a flaw, its
 * keys left unread: each key written beside those told at itself, or where there is none, the whole map told as [kind].
 */
internal fun Keys.playsAs(kind: String, needs: Set<String>, may: Set<String> = emptySet(), shaped: Boolean = true): Boolean {
    val others = writtenKeys.filterNot { it == "kind" || it in needs || it in may }
    if (shaped && needs.all(::has) && others.isEmpty()) return true
    leaveTheRest()
    if (others.isEmpty()) tellWhole(kind) else others.forEach { tellAt(it, it) }
    return false
}

private fun placeOf(at: String, key: String) = if (at.isEmpty()) key else "$at.$key"
