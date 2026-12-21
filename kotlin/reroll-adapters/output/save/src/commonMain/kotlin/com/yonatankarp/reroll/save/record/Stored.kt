package com.yonatankarp.reroll.save.record

/**
 * A value as a save stores it, in no encoding: what a save format writes and reads back, and all a rule system's save
 * code writes and reads. It is the save's own shape, laid out by whoever writes it, not a copy of a domain class.
 */
sealed interface Stored {
    /** Text, as it is. */
    data class Text(val text: String) : Stored

    /** A whole number. */
    data class Whole(val whole: Long) : Stored {
        constructor(whole: Int) : this(whole.toLong())
    }

    /** True or false. */
    data class Truth(val truth: Boolean) : Stored

    /** [items] in their order, kept as they are now whatever becomes of the list given. Two alike are equal. */
    class Listed(items: List<Stored>) : Stored {
        val items: List<Stored> = items.toList()

        override fun equals(other: Any?): Boolean = other is Listed && other.items == items

        override fun hashCode(): Int = items.hashCode()

        override fun toString(): String = "Listed($items)"
    }

    /**
     * [fields] by name, in the order given, which is the order they are written in and read: kept as they are now
     * whatever becomes of the map given. Two alike are equal, whatever their order.
     */
    class Record(fields: Map<String, Stored>) : Stored {
        val fields: Map<String, Stored> = fields.toMap()

        override fun equals(other: Any?): Boolean = other is Record && other.fields == fields

        override fun hashCode(): Int = fields.hashCode()

        override fun toString(): String = "Record($fields)"
    }

    /** Nothing, said in place of a value: an optional field holding it reads as absent, and nothing else reads it. */
    data object None : Stored

    /**
     * What a format read that is none of the values above, such as a number with a fraction: no reader takes it, so
     * reading it refuses the save where it stands, and only there.
     */
    data object Unreadable : Stored
}
