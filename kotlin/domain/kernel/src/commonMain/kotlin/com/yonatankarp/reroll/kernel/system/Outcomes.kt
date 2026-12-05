package com.yonatankarp.reroll.kernel.system

import kotlin.jvm.JvmInline

/** The results a check can have in a system, and the groups of them a story may name at once. */
class Outcomes(keys: List<Key>, groups: Map<Name, List<Key>> = emptyMap()) {
    val keys: List<Key> = keys.toList()
    private val groups: Map<Name, List<Key>> = groups.mapValues { it.value.toList() }

    init {
        require(this.keys.isNotEmpty()) { "must declare at least one outcome" }
        require(this.keys.toSet().size == this.keys.size) { "outcome keys must be unique" }
        for ((group, members) in this.groups) {
            require(this.keys.none { it.value == group.value }) {
                "outcome group \"$group\" has the same name as a key"
            }
            for (member in members) {
                require(member in this.keys) { "outcome group \"$group\" has unknown key \"$member\"" }
            }
        }
    }

    /** The outcomes a story means by [name]: the one with that key, or that group's. Null when it is neither. */
    fun named(name: Name): List<Key>? =
        keys.find { it.value == name.value }?.let(::listOf) ?: groups[name]

    /** How a story names one result of a check. */
    @JvmInline
    value class Key(val value: String) {
        init {
            require(value.isNotBlank()) { "An outcome key can't be blank" }
        }

        override fun toString(): String = value
    }

    /** What a story calls the way a check came out: one outcome's key, or a group of outcomes. */
    @JvmInline
    value class Name(val value: String) {
        init {
            require(value.isNotBlank()) { "An outcome name can't be blank" }
        }

        override fun toString(): String = value
    }
}
