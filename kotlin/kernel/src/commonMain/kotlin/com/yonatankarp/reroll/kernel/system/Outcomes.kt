package com.yonatankarp.reroll.kernel.system

/** The results a check can have in a system, and the groups of them a story may name at once. */
class Outcomes(keys: List<OutcomeKey>, groups: Map<OutcomeName, List<OutcomeKey>> = emptyMap()) {
    val keys: List<OutcomeKey> = keys.toList()
    private val groups: Map<OutcomeName, List<OutcomeKey>> = groups.mapValues { it.value.toList() }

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
    fun named(name: OutcomeName): List<OutcomeKey>? =
        keys.find { it.value == name.value }?.let(::listOf) ?: groups[name]
}
