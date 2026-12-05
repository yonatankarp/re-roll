package com.yonatankarp.reroll.kernel.system

/** The results a check can have in a system, and the [groups] of them a story may name at once. */
class Outcomes(keys: List<OutcomeKey>, groups: Map<String, List<OutcomeKey>> = emptyMap()) {
    val keys: List<OutcomeKey> = keys.toList()
    val groups: Map<String, List<OutcomeKey>> = groups.mapValues { it.value.toList() }

    init {
        require(this.keys.isNotEmpty()) { "must declare at least one outcome" }
        require(this.keys.toSet().size == this.keys.size) { "outcome keys must be unique" }
        for ((group, members) in this.groups) {
            require(group.isNotBlank()) { "an outcome group needs a name" }
            require(this.keys.none { it.value == group }) { "outcome group \"$group\" has the same name as a key" }
            for (member in members) {
                require(member in this.keys) { "outcome group \"$group\" has unknown key \"$member\"" }
            }
        }
    }
}
