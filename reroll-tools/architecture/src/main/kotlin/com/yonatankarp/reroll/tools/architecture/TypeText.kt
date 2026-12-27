package com.yonatankarp.reroll.tools.architecture

import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.KTypeParameter
import kotlin.reflect.KTypeProjection
import kotlin.reflect.KVariance

// shortcut: a function type reads as Function1<A, R> and an extension member loses its receiver; none is declared
// in main code yet, so write them as Kotlin does when the first one is.

/** A type as a reader writes it: no package, `Owner.Nested` for a nested class. */
fun KType.text(): String {
    val name = when (val classifier = classifier) {
        // Reflection gives Nothing as the class it compiles to.
        is KClass<*> -> if (classifier.java == Void::class.java) "Nothing" else classifier.nestedName()
        is KTypeParameter -> classifier.name
        else -> error("$this is neither a class nor a type parameter")
    }
    val written = if (arguments.isEmpty()) "" else arguments.joinToString(prefix = "<", postfix = ">") { it.text() }
    return name + written + if (isMarkedNullable) "?" else ""
}

/** `Clock.Threshold` for a class nested in `Clock`. */
fun KClass<*>.nestedName(): String =
    generateSequence(this) { it.java.enclosingClass?.kotlin }.toList().asReversed()
        .joinToString(".") { it.simpleName.orEmpty() }

/** `out E : SystemEffect`; the bound every type parameter has, `Any?`, is left out. */
fun KTypeParameter.text(): String {
    val bounds = upperBounds.filterNot { it.classifier == Any::class && it.isMarkedNullable }
    val bound = if (bounds.isEmpty()) "" else bounds.joinToString(" & ", prefix = " : ") { it.text() }
    return variance.prefix() + name + bound
}

private fun KTypeProjection.text(): String {
    val (variance, type) = this
    return if (variance == null || type == null) "*" else variance.prefix() + type.text()
}

private fun KVariance.prefix(): String = when (this) {
    KVariance.INVARIANT -> ""
    KVariance.IN -> "in "
    KVariance.OUT -> "out "
}
