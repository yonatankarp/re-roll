package com.yonatankarp.reroll.tools.architecture

import kotlin.reflect.KCallable
import kotlin.reflect.KClass
import kotlin.reflect.KParameter
import kotlin.reflect.KProperty
import kotlin.reflect.KType
import kotlin.reflect.KVisibility
import kotlin.reflect.full.companionObject
import kotlin.reflect.full.declaredMemberProperties
import kotlin.reflect.full.declaredMembers
import kotlin.reflect.full.isSubclassOf
import kotlin.reflect.full.primaryConstructor

/**
 * A Mermaid class diagram of [classes], one box each. A companion's members are drawn as its owner's static members.
 *
 * Arrows: a supertype of ours is extended (`<|--`) or implemented (`<|..`), and is drawn as an empty box when it is not
 * one of [classes]. A property whose type names another box holds it (`-->`), or owns it (`*--`) when that box is
 * nested in the property's class. A property whose type names a folded value class refers by id (`..>`) to its owner.
 * Every property draws its arrows, hidden or not: what a class holds is its structure even when the field is private.
 */
fun classDiagram(classes: List<KClass<*>>, settings: Settings): String {
    val visible = classes.filter { !it.isCompanion && it.visibility !in settings.hiddenVisibilities }
    val folded = visible.filter { settings.foldValueClasses && it.isValue && it.java.enclosingClass != null }
    val boxes = (visible - folded.toSet()).sortedBy { it.nestedName() }
    val inheritances = boxes.flatMap { box -> box.supertypes.mapNotNull { it.inheritedBy(box) } }
    val shared = (boxes + inheritances.map { it.supertype }).distinct()
        .groupBy { it.nestedName() }.filterValues { it.size > 1 }
    require(shared.isEmpty()) {
        "These would share a box: ${shared.values.map { types -> types.map { it.qualifiedName } }}"
    }
    val arrows = boxes.flatMap { properties(it, boxes, folded) }
        .groupBy({ Triple(it.from, it.arrow, it.to) }, { it.label })
        .map { (arrow, labels) ->
            "`${arrow.first}` ${arrow.second} `${arrow.third}` : ${labels.sorted().joinToString(", ")}"
        }
    val lines = boxes.flatMap { box(it, folded, settings) } + inheritances.map { it.line() }.sorted() + arrows.sorted()
    return (listOf("classDiagram") + lines.map { "    $it" }).joinToString("\n")
}

private fun box(type: KClass<*>, folded: List<KClass<*>>, settings: Settings): List<String> {
    val parameters = if (type.typeParameters.isEmpty()) {
        ""
    } else {
        type.typeParameters.joinToString(prefix = "~", postfix = "~") { it.text().escaped() }
    }
    val body = listOfNotNull(type.stereotype()?.let { "<<$it>>" }) +
        type.java.declaredFields.filter { it.isEnumConstant }.map { it.name } +
        folded.filter { it.java.enclosingClass == type.java }.map { value ->
            val held = value.primaryConstructor?.parameters.orEmpty().joinToString { "${it.name}: ${it.type.text()}" }
            "value ${value.simpleName}($held)".escaped()
        } +
        type.members(settings).map { it.line }
    val header = "class `${type.nestedName()}`$parameters"
    return if (body.isEmpty()) listOf(header) else listOf("$header {") + body.map { "    $it" } + "}"
}

private fun KClass<*>.stereotype(): String? = when {
    isSealed -> if (java.isInterface) "sealed interface" else "sealed"
    java.isInterface -> "interface"
    java.isEnum -> "enum"
    isData -> if (objectInstance != null) "data object" else "data"
    isValue -> "value"
    objectInstance != null -> "object"
    isAbstract -> "abstract"
    else -> null
}

private class Member(val signature: String, val line: String)

private fun KClass<*>.members(settings: Settings): List<Member> {
    val companion = companionObject?.takeIf { it.visibility !in settings.hiddenVisibilities }
    val own = declaredMembers.mapNotNull { it.member(static = false, settings) }
    val static = companion?.declaredMembers.orEmpty().mapNotNull { it.member(static = true, settings) }
    return (own + static).sortedBy { it.signature }
}

private fun KCallable<*>.member(static: Boolean, settings: Settings): Member? {
    val type = returnType.text()
    val parameters = parameters.filter { it.kind == KParameter.Kind.VALUE }
        .joinToString { "${it.name}: ${it.type.text()}" }
    val signature = if (this is KProperty<*>) "$name: $type" else "$name($parameters): $type"
    if (visibility in settings.hiddenVisibilities || settings.hiddenMembers.any { it.matches(signature) }) return null
    val marker = if (static) "$" else ""
    val line = if (this is KProperty<*>) {
        "$name: $type$marker"
    } else {
        "$name($parameters)${marker.ifEmpty { if (isAbstract) "*" else "" }} $type"
    }
    return Member(signature, visibility.symbol() + line.escaped())
}

private fun KVisibility?.symbol(): String = when (this) {
    KVisibility.PUBLIC -> "+"
    KVisibility.PROTECTED -> "#"
    KVisibility.INTERNAL -> "~"
    KVisibility.PRIVATE -> "-"
    null -> ""
}

/** A box's supertype declared in our packages, as written with its arguments. */
private class Inheritance(val supertype: KClass<*>, val written: KType, val box: KClass<*>) {
    fun line(): String {
        val arrow = if (supertype.java.isInterface) "<|.." else "<|--"
        val arguments = if (written.arguments.isEmpty()) "" else " : ${written.text().escaped()}"
        return "`${supertype.nestedName()}` $arrow `${box.nestedName()}`$arguments"
    }
}

/** `Any`, `Enum`, `Comparable` and the like are not ours, and give no arrow. */
private fun KType.inheritedBy(box: KClass<*>): Inheritance? = when (val classifier = classifier) {
    is KClass<*> -> if (classifier.java.name.startsWith("$ROOT.")) Inheritance(classifier, this, box) else null
    else -> null
}

private class Arrow(val from: String, val arrow: String, val to: String, val label: String)

private fun properties(owner: KClass<*>, boxes: List<KClass<*>>, folded: List<KClass<*>>): List<Arrow> =
    owner.declaredMemberProperties.flatMap { property ->
        val named = property.returnType.classes()
        val held = named.filter { it in boxes && it != owner }
        // An id a variant inherits from its sealed owner is the owner's own, already joined to it by inheritance.
        val byId = named.filter { it in folded }.map { it.java.enclosingClass.kotlin }
            .filter { it in boxes && !owner.isSubclassOf(it) && it !in held }
        held.map {
            Arrow(owner.nestedName(), if (it.isNestedIn(owner)) "*--" else "-->", it.nestedName(), property.name)
        } +
            byId.map { Arrow(owner.nestedName(), "..>", it.nestedName(), property.name) }
    }.distinctBy { listOf(it.from, it.arrow, it.to, it.label) }

private fun KType.classes(): List<KClass<*>> {
    val own = when (val classifier = classifier) {
        is KClass<*> -> listOf(classifier)
        else -> emptyList()
    }
    return own + arguments.flatMap { it.type?.classes().orEmpty() }
}

private fun KClass<*>.isNestedIn(owner: KClass<*>): Boolean =
    generateSequence(java.enclosingClass) { it.enclosingClass }.any { it == owner.java }

private fun String.escaped(): String = replace("<", "#lt;").replace(">", "#gt;")
