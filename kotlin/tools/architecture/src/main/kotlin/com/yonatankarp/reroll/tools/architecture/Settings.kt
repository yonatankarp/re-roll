package com.yonatankarp.reroll.tools.architecture

import kotlin.reflect.KClass
import kotlin.reflect.KVisibility

/**
 * What the generated diagrams leave out or simplify. The default leaves everything in.
 *
 * [hiddenMembers] are matched against a member's whole signature as Kotlin writes it, `name: Type` or
 * `name(param: Type): Type`. A hidden visibility hides members and classes alike. A folded value class is a nested
 * value class drawn as one line in its owner's box; a property of its type points at the owner, as a reference by id.
 * The component view titles a layer, a module path's first folder, by [layers] and a module by [domains]; one not
 * named there keeps its folder or path.
 */
data class Settings(
    val layers: Map<String, String> = emptyMap(),
    val domains: Map<String, String> = emptyMap(),
    val hiddenMembers: List<Regex> = emptyList(),
    val hiddenVisibilities: Set<KVisibility> = emptySet(),
    val foldValueClasses: Boolean = false,
    val views: List<View> = emptyList(),
)

/**
 * A diagram across packages: the [types] named and the types nested in them, between the `generated: [name]` markers
 * of architecture.md.
 */
data class View(val name: String, val types: List<KClass<*>>)
