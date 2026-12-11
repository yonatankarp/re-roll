package com.yonatankarp.reroll.save.run

import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.KIND
import com.yonatankarp.reroll.save.record.Stored

/**
 * One family of the save's own kinds, each named once: a kind is made in the table with how it is written and how it
 * is read, so the save can write no kind it cannot read back.
 */
internal class KindTable<T> {
    private val readers = mutableMapOf<String, (Fields) -> T>()

    /** The kind [name], its [fields] written after its name, in their order, and read back by [read]; a kind with none has none. */
    fun <K : T> kind(
        name: String,
        fields: (K) -> List<Pair<String, Stored>> = { emptyList() },
        read: (Fields) -> K,
    ): Kind<K> {
        require(readers.put(name, read) == null) { "The save already has a kind named $name" }
        return Kind(name, fields)
    }

    /** The thing of [kind] read from its [fields], or none when the kind is not one of the table's. */
    fun read(kind: String, fields: Fields): T? = readers[kind]?.invoke(fields)

    /** A kind of the table, which writes one of its things as a record naming it. */
    class Kind<K>(private val name: String, private val fields: (K) -> List<Pair<String, Stored>>) {
        fun write(thing: K): Stored.Record =
            Stored.Record(mapOf(KIND to Stored.Text(name), *fields(thing).toTypedArray()))
    }
}
