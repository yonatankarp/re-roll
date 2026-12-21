package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw

/**
 * The fields of one stored record of a save, read where it stands in the save: [at], the names and indices that lead
 * to it from the save's top. A field missing, of another shape, or that does not read as what is asked for leaves the
 * save unreadable as malformed at that field; nothing read from it is ever half built. Each reader has an optional
 * twin, `…OrNull`, which gives null for a field that is missing or holds [Stored.None] and refuses one that holds
 * anything else it cannot read, so a field added to a save after saves exist reads as absent from those before it.
 */
class Fields internal constructor(private val record: Stored.Record, private val at: String) {
    /** The text under [key]. */
    fun text(key: String): String = field(key, Item.text)

    fun textOrNull(key: String): String? = fieldOrNull(key, Item.text)

    /** The whole number under [key], one an `Int` holds. */
    fun whole(key: String): Int = field(key, Item.whole)

    fun wholeOrNull(key: String): Int? = fieldOrNull(key, Item.whole)

    /** The whole number under [key]. */
    fun longWhole(key: String): Long = field(key, Item.longWhole)

    fun longWholeOrNull(key: String): Long? = fieldOrNull(key, Item.longWhole)

    /** The truth value under [key]. */
    fun truth(key: String): Boolean = field(key, Item.truth)

    fun truthOrNull(key: String): Boolean? = fieldOrNull(key, Item.truth)

    /** What the text under [key] reads as, by [read], which gives none, or refuses, for a text that names nothing. */
    fun <T> value(key: String, read: (String) -> T?): T = field(key, Item.value(read))

    fun <T> valueOrNull(key: String, read: (String) -> T?): T? = fieldOrNull(key, Item.value(read))

    /** What the record under [key] reads as, by [read]. */
    fun <T> record(key: String, read: (Fields) -> T): T = field(key, Item.record(read))

    fun <T> recordOrNull(key: String, read: (Fields) -> T): T? = fieldOrNull(key, Item.record(read))

    /** What each item of the list under [key] reads as by [item], in the list's order. */
    fun <T> list(key: String, item: Item<T>): List<T> = field(key, Item.list(item))

    fun <T> listOrNull(key: String, item: Item<T>): List<T>? = fieldOrNull(key, Item.list(item))

    /** What each field of the record under [key] holds, read by [item], each under its name read by [name]. */
    fun <K, T> map(key: String, name: (String) -> K?, item: Item<T>): Map<K, T> = field(key, Item.map(name, item))

    fun <K, T> mapOrNull(key: String, name: (String) -> K?, item: Item<T>): Map<K, T>? =
        fieldOrNull(key, Item.map(name, item))

    /** What this record reads as by [read] for the kind it names, which gives none for a kind it does not know. */
    internal fun <T> ofKind(read: (String) -> T?): T {
        val kind = text(KIND)
        return read(kind) ?: throw Flawed(SaveFlaw.UnknownKind(at, kind))
    }

    private fun <T> field(key: String, item: Item<T>): T = item.read(record.fields[key], "$at.$key")

    private fun <T> fieldOrNull(key: String, item: Item<T>): T? =
        record.fields[key]?.takeUnless { it is Stored.None }?.let { item.read(it, "$at.$key") }

    /**
     * How one stored value is read, as an item of a list or a map, or as a field: each refuses what it cannot read
     * as malformed where the value stands.
     */
    class Item<out T> private constructor(private val reading: (Stored?, String) -> T) {
        internal fun read(stored: Stored?, at: String): T = reading(stored, at)

        companion object {
            val text: Item<String> = Item { stored, at ->
                when (stored) {
                    is Stored.Text -> stored.text
                    is Stored.Whole, is Stored.Truth, is Stored.Listed, is Stored.Record, Stored.None, Stored.Unreadable,
                    null,
                    -> throw malformed(at)
                }
            }

            val longWhole: Item<Long> = Item { stored, at ->
                when (stored) {
                    is Stored.Whole -> stored.whole
                    is Stored.Text, is Stored.Truth, is Stored.Listed, is Stored.Record, Stored.None, Stored.Unreadable,
                    null,
                    -> throw malformed(at)
                }
            }

            /** A whole number an `Int` holds. */
            val whole: Item<Int> = Item { stored, at ->
                longWhole.read(stored, at).takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt() ?: throw malformed(at)
            }

            val truth: Item<Boolean> = Item { stored, at ->
                when (stored) {
                    is Stored.Truth -> stored.truth
                    is Stored.Text, is Stored.Whole, is Stored.Listed, is Stored.Record, Stored.None, Stored.Unreadable,
                    null,
                    -> throw malformed(at)
                }
            }

            /** Text read by [read], which gives none, or refuses, for a text that names nothing. */
            fun <T> value(read: (String) -> T?): Item<T> = Item { stored, at -> parsed(text.read(stored, at), at, read) }

            /** A record read by [read]. */
            fun <T> record(read: (Fields) -> T): Item<T> = Item { stored, at -> built(record(stored, at), at, read) }

            /** A list, each item read by [item], in its order. */
            fun <T> list(item: Item<T>): Item<List<T>> = Item { stored, at ->
                listed(stored, at).items.mapIndexed { index, held -> item.read(held, "$at.$index") }
            }

            /** A record of names, each field read by [item] under its name read by [name], in its order. */
            fun <K, T> map(name: (String) -> K?, item: Item<T>): Item<Map<K, T>> = Item { stored, at ->
                record(stored, at).fields.entries.associate { (key, held) ->
                    parsed(key, "$at.$key", name) to item.read(held, "$at.$key")
                }
            }
        }
    }

    /** What reading a stored record gave. */
    sealed interface Read<out T> {
        /** The record reads as [value]. */
        data class Value<out T>(val value: T) : Read<T>

        /** The record cannot be read, for [flaw], the first found. */
        data class Refused(val flaw: SaveFlaw) : Read<Nothing>
    }

    companion object {
        /**
         * What [record], read as the top of a save, reads as by [read], or the first flaw found in it. A value a
         * reader refuses with an `IllegalArgumentException` (or a subclass of it, the rules' own `Refusal` among them)
         * is a flaw, malformed where it stands: a domain value's constructor `require`s what it can hold, and a save is
         * where values come in from outside. Anything else a reader throws, such as an `IllegalStateException`, is a
         * bug in that reader and is thrown on, never taken for a damaged save.
         */
        fun <T> read(record: Stored.Record, read: (Fields) -> T): Read<T> = try {
            Read.Value(built(record, TOP, read))
        } catch (flawed: Flawed) {
            Read.Refused(flawed.flaw)
        }

        private const val TOP = "save"

        private fun malformed(at: String) = Flawed(SaveFlaw.Malformed(at))

        private fun record(stored: Stored?, at: String): Stored.Record = when (stored) {
            is Stored.Record -> stored
            is Stored.Text, is Stored.Whole, is Stored.Truth, is Stored.Listed, Stored.None, Stored.Unreadable, null ->
                throw malformed(at)
        }

        private fun listed(stored: Stored?, at: String): Stored.Listed = when (stored) {
            is Stored.Listed -> stored
            is Stored.Text, is Stored.Whole, is Stored.Truth, is Stored.Record, Stored.None, Stored.Unreadable, null ->
                throw malformed(at)
        }

        // A domain value refuses to be built from what it cannot hold; read from a save, that is a malformed field.
        private fun <T> parsed(text: String, at: String, read: (String) -> T?): T = try {
            read(text)
        } catch (refused: IllegalArgumentException) {
            throw malformed(at)
        } ?: throw malformed(at)

        private fun <T> built(record: Stored.Record, at: String, read: (Fields) -> T): T = try {
            read(Fields(record, at))
        } catch (refused: IllegalArgumentException) {
            throw malformed(at)
        }
    }
}
