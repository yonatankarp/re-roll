package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Flaw
import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import com.yonatankarp.reroll.yaml.plugin.Problem
import com.yonatankarp.reroll.yaml.plugin.Shape
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The keys of one map d6 reads, read one after another in the order its schema lists them, each flaw at its place
 * in the map, so every thing wrong with it is told and none stops the rest being read.
 */
internal class Item(private val map: Yaml.Mapping) {
    private val read = mutableListOf<String>()
    private val flaws = mutableListOf<Flaw>()
    private val notPlayed = mutableListOf<NotPlayedYet>()

    /** The value of [key], which must be written, or null when it is not what [reads] asks for. */
    fun <T> required(key: String, reads: Reads<T>): T? = reads(map[key], key, flaws).also { read += key }

    /** The value of [key], or null when it is not written, or not what [reads] asks for. */
    fun <T> optional(key: String, reads: Reads<T>): T? = if (map[key] == null) null.also { read += key } else required(key, reads)

    /** The value of [key], read and checked as [required] does, and told as a piece d6 does not play yet. */
    fun <T> notPlayed(key: String, reads: Reads<T>) {
        required(key, reads)
        notPlayed += NotPlayedYet(key, key)
    }

    /** Nothing, for [problem] with the value of [key], which its reader took. */
    fun refuse(key: String, problem: Problem): Nothing? = null.also { flaws += Flaw(key, problem) }

    companion object {
        /**
         * [value] as a map whose keys [keys] reads to what it says; with [strict], a key it does not read is told,
         * all such keys as one flaw of the whole map, in the order written, after the keys it reads.
         */
        fun <T> read(value: Yaml, strict: Boolean, keys: Item.() -> T?): Decoded<T> {
            val map = when (value) {
                is Yaml.Mapping -> value
                is Yaml.Sequence, is Yaml.Text, is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing ->
                    return Decoded.Refused(listOf(Flaw("", Problem.WrongShape(Shape.Map, value.shape))))
            }
            val item = Item(map)
            val got = item.keys()
            val unknown = map.entries.map { it.first }.filter { it !in item.read }
            if (strict && unknown.isNotEmpty()) item.flaws += Flaw("", Problem.UnknownKeys(unknown))
            return if (got != null && item.flaws.isEmpty()) Decoded.Read(got, item.notPlayed) else Decoded.Refused(item.flaws)
        }
    }
}
