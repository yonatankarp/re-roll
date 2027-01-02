package com.yonatankarp.reroll.yaml.system

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The keys of one map of a rule system's entry or story part, [at] its place in it, read one after another, each flaw
 * at its place, so every thing wrong with it is told and none stops the rest being read. A key the content knows of
 * but the rules do not play is told as a piece not played yet; a key nobody knows of is a flaw of the whole map.
 */
class Keys internal constructor(private val map: Yaml.Mapping, private val at: String, private val found: Found) {
    private val read = mutableListOf<String>()

    // The pieces told before this map was read, so what it tells itself can be counted.
    private val toldBefore = found.notPlayed.size

    /** The value of [key], which must be written, or null when it is not what [reads] asks for. */
    fun <T> required(key: String, reads: Reads<T>): T? = reads(map[key], placeOf(key), found).also { read += key }

    /** The value of [key], or null when it is not written, or not what [reads] asks for. */
    fun <T> optional(key: String, reads: Reads<T>): T? =
        if (map[key] == null) null.also { read += key } else required(key, reads)

    /**
     * Each of [keys] that is written, told as a piece not played yet and left unread. An empty list or map writes
     * nothing to play, so it is not told.
     */
    fun notPlayed(vararg keys: String) {
        keys.forEach { key ->
            read += key
            if (writesSomething(map[key])) found.notPlayed += NotPlayedYet(placeOf(key), key)
        }
    }

    /**
     * Each of [keys] that is written, as a piece not played yet that keeps its part of a story from playing, since the
     * rules would work out the rest otherwise without it.
     */
    fun refusingNotPlayed(vararg keys: String) {
        keys.forEach { key ->
            read += key
            if (writesSomething(map[key])) found.refusing += NotPlayedYet(placeOf(key), key)
        }
    }

    /** Nothing, with the value of [key] told as the [piece] not played yet that keeps its part from playing. */
    fun refuseAt(key: String, piece: String): Nothing? = null.also { found.refusing += NotPlayedYet(placeOf(key), piece) }

    /** Every key not read yet, left unread and unchecked, as an entry the rules do not play leaves its own. */
    fun leaveTheRest() {
        read += map.entries.map { it.first }
    }

    /**
     * Each of [keys] that is written as true, told as a piece not played yet; false, as an option left off, writes
     * nothing to play.
     */
    fun notPlayedWhenTrue(vararg keys: String) {
        keys.forEach { key ->
            if (optional(key, Values.trueOrFalse) == true) found.notPlayed += NotPlayedYet(placeOf(key), key)
        }
    }

    /** Nothing, with the value of [key] told as the [piece] not played yet, as a word it is written with. */
    fun tellAt(key: String, piece: String): Nothing? = null.also { found.notPlayed += NotPlayedYet(placeOf(key), piece) }

    /** Nothing, with the whole map told as the [piece] not played yet. */
    fun tellWhole(piece: String): Nothing? = null.also { found.notPlayed += NotPlayedYet(at, piece) }

    /** Whether nothing in this map has been told as not played, so what it reads plays as written. */
    val allPlayed: Boolean get() = found.notPlayed.size == toldBefore

    /** The value written for [key], as it is written, or null. */
    fun written(key: String): Yaml? = map[key]

    /** The text written for [key], or null when it holds none, as when it is a list or not written. */
    fun writtenText(key: String): String? = when (val value = map[key]) {
        is Yaml.Text -> value.text
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }

    /** The number written for [key], or null when it holds none. */
    fun writtenNumber(key: String): Double? = when (val value = map[key]) {
        is Yaml.Number -> value.value
        null, is Yaml.Mapping, is Yaml.Sequence, is Yaml.Text, is Yaml.TrueOrFalse, Yaml.Nothing -> null
    }

    /** The keys written, in the order written. */
    val writtenKeys: List<String> get() = map.entries.map { it.first }

    /** Whether [key] is written at all. */
    fun has(key: String): Boolean = map[key] != null

    /** Nothing, for [problem] with the value of [key]. */
    fun refuse(key: String, problem: Problem): Nothing? = null.also { found.flaws += Flaw(placeOf(key), problem) }

    /** Nothing, for [problem] with the whole map. */
    fun refuseWhole(problem: Problem): Nothing? = null.also { found.flaws += Flaw(at, problem) }

    /** How many pieces of the entry have been told as not played yet, as far as it has been read. */
    val told: Int get() = found.notPlayed.size

    private fun writesSomething(value: Yaml?): Boolean = when (value) {
        null -> false
        is Yaml.Sequence -> value.items.isNotEmpty()
        is Yaml.Mapping -> value.entries.isNotEmpty()
        is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> true
    }

    private fun placeOf(key: String) = if (at.isEmpty()) key else "$at.$key"

    // Every key written that nothing read, as one flaw of the whole map, in the order written.
    private fun close() {
        val unknown = map.entries.map { it.first }.filter { it !in read }
        if (unknown.isNotEmpty()) found.flaws += Flaw(at, Problem.UnknownKeys(unknown))
    }

    companion object {
        /** A map read by [keys], [at] its place, where no key but those it reads may be written. */
        fun <T> map(keys: Keys.() -> T?): Reads<T> = { value, at, found ->
            when (value) {
                is Yaml.Mapping -> Keys(value, at, found).run { keys().also { close() } }
                null, is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                    null.also { found.flaws += Flaw(at, Problem.WrongShape(Shape.Map, value?.shape ?: Shape.Absent)) }
            }
        }

        /** The entry [item] as [keys] reads it, with each piece of it not played yet, or each thing wrong with it. */
        fun <T> entry(item: Yaml, keys: Keys.() -> T?): Decoded<T> {
            val found = Found()
            val read = map(keys)(item, "", found)
            return if (read != null && found.flaws.isEmpty()) Decoded.Read(read, found.notPlayed) else Decoded.Refused(found.flaws)
        }
    }
}
