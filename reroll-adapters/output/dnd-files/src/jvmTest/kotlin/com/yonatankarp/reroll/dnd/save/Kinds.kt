package com.yonatankarp.reroll.dnd.save

import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType
import java.util.Collections
import java.util.IdentityHashMap

/**
 * Every kind a value of [type] can be: [type] itself when it is not sealed, or else every kind of each type it permits,
 * so a kind added to a sealed type is among them without being listed.
 */
fun kindsOf(type: Class<*>): Set<Class<*>> =
    if (type.isSealed) type.permittedSubclasses.flatMap { kindsOf(it) }.toSet() else setOf(type)

/** The kind each of [values] is. */
fun kindsAmong(values: List<Any>): Set<Class<*>> = values.map { it.javaClass }.toSet()

/**
 * The kind of [value] and of everything it holds, down through the fields of each and the lists, sets and maps among
 * them; the platform's own values (texts, numbers, times) are kinds with nothing beneath.
 */
fun kindsHeldBy(value: Any): Set<Class<*>> {
    val kinds = mutableSetOf<Class<*>>()
    val met = Collections.newSetFromMap(IdentityHashMap<Any, Boolean>())
    val waiting = ArrayDeque(listOf(value))
    while (waiting.isNotEmpty()) {
        val next = waiting.removeFirst()
        if (!met.add(next)) continue
        kinds += next.javaClass
        when (next) {
            is Iterable<*> -> waiting.addAll(next.filterNotNull())
            is Map<*, *> -> waiting.addAll((next.keys + next.values).filterNotNull())
            is Enum<*>, is CharSequence, is Number, is Boolean, is Char -> Unit
            else -> if (!next.javaClass.isOfThePlatform() && !next.javaClass.isReadById()) waiting.addAll(fieldsOf(next.javaClass).mapNotNull { it.get(next) })
        }
    }
    return kinds
}

/** Every sealed type a field of one of [kinds] is written as, or holds in a list, set or map. */
fun sealedTypesHeldBy(kinds: Set<Class<*>>): Set<Class<*>> =
    kinds.filterNot { it.isOfThePlatform() || it.isReadById() }.flatMap { kind -> fieldsOf(kind).flatMap { typesIn(it.genericType) } }.filter { it.isSealed }.toSet()

/** Whether a value of this kind is the rulebook's, with an id of its own the save writes in its place. */
private fun Class<*>.isReadById() = declaredClasses.any { it.simpleName == "Id" }

private fun Class<*>.isOfThePlatform() = name.startsWith("java.") || name.startsWith("kotlin.")

private fun fieldsOf(kind: Class<*>) =
    generateSequence(kind) { it.superclass }.takeWhile { !it.isOfThePlatform() }.flatMap { it.declaredFields.asSequence() }
        .filterNot { Modifier.isStatic(it.modifiers) }
        .onEach { it.isAccessible = true }
        .toList()

private fun typesIn(type: Type): List<Class<*>> = when (type) {
    is Class<*> -> listOf(type)
    is ParameterizedType -> type.actualTypeArguments.flatMap(::typesIn)
    is WildcardType -> type.upperBounds.flatMap(::typesIn)
    else -> emptyList()
}
