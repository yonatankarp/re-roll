package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The keys of one map of a story file at [at], read one after another in the order its rules list them; then the
 * keys it may not have, as written; then any rule about the map as a whole.
 */
internal class Fields(private val map: Yaml.Mapping, private val at: String) {
    private val known = mutableListOf<String>()
    private val flaws = mutableListOf<Flaw>()

    /** A key read on its own, as the `kind` that says which keys the rest are. */
    fun known(key: String) {
        known += key
    }

    /** What is written under [key], as it is, or null when nothing is. */
    fun written(key: String): Yaml? = map[key]

    /** The value of [key], which must be written. */
    fun <T> required(key: String, reads: Reads<T>): Got<T> = note(key, reads(map[key], placeOf(at, key)))

    /** The value of [key], or null when it is not written. */
    fun <T> optional(key: String, reads: Reads<T>): Got<T?> =
        if (map[key] == null) Got.Value(null).also { known += key } else required(key, reads)

    /** The value of [key], or [default] when it is not written. */
    fun <T> defaulted(key: String, default: T, reads: Reads<T>): Got<T> =
        if (map[key] == null) Got.Value(default).also { known += key } else required(key, reads)

    /**
     * What the map says: [value], when nothing is wrong with it. Keys it may not have are told after its keys, and
     * [rule], about the map as a whole, after them, unless the map is no longer one of its kind.
     */
    fun <T> done(rule: () -> Problem? = { null }, value: () -> T): Got<T> {
        val unknown = map.entries.map { it.first }.filter { it !in known }
        if (unknown.isNotEmpty()) flaws += Flaw(at, Problem.UnknownKeys(unknown))
        if (flaws.none { it.problem.stops }) rule()?.let { flaws += Flaw(at, it) }
        return gotUnless(flaws, value)
    }

    private fun <T> note(key: String, got: Got<T>): Got<T> {
        known += key
        flaws += got.flaws
        return got
    }
}
