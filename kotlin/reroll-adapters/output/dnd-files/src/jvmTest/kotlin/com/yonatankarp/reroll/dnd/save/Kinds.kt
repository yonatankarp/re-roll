package com.yonatankarp.reroll.dnd.save

/**
 * Every kind a value of [type] can be: [type] itself when it is not sealed, or else every kind of each type it permits,
 * so a kind added to a sealed type is among them without being listed.
 */
fun kindsOf(type: Class<*>): Set<Class<*>> =
    if (type.isSealed) type.permittedSubclasses.flatMap { kindsOf(it) }.toSet() else setOf(type)

/** The kind each of [values] is. */
fun kindsAmong(values: List<Any>): Set<Class<*>> = values.map { it.javaClass }.toSet()
