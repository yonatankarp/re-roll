package com.yonatankarp.reroll.dnd.dice

import kotlin.jvm.JvmInline

/** A face a d20 shows, 1 to 20. Faces compare by their number: a natural 20 is the highest. */
@JvmInline
value class D20Face private constructor(val value: Int) : Comparable<D20Face> {
    override fun compareTo(other: D20Face): Int = value.compareTo(other.value)

    override fun toString(): String = value.toString()

    companion object {
        /** The face a natural 1 shows, which fails an attack and a Death Saving Throw twice. */
        val ONE = D20Face(1)

        /** The face a natural 20 shows, which lands an attack as a Critical Hit and revives the dying. */
        val TWENTY = D20Face(Die.D20.sides)

        fun parse(value: Int): D20Face? = if (value in 1..Die.D20.sides) D20Face(value) else null

        fun of(value: Int): D20Face = requireNotNull(parse(value)) { "A d20 shows 1 to ${Die.D20.sides}, not $value" }
    }
}
