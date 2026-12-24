package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.system.precedence
import com.yonatankarp.reroll.dnd.yaml.RulesRead
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The rules a book requires: several rules plugins, each read with every plugin it requires, in the order the book
 * names them, or why they cannot be read.
 */
internal sealed interface RequiredRules {
    /**
     * The [ids] of every plugin read, ranked as D&D ranks plugins ([precedence]: the Player's Handbook, the Monster
     * Manual and the Dungeon Master's Guide first, the SRD last), then in the order named, each plugin's in its own rank
     * and an id met again left where it was first met; and each entry as its file writes it, [written], from the first
     * plugin read that holds it. A name looked up among the ids meets the best-ranked entry first, and a monster's spell
     * is the first of its printings in this order with an activation, or the first where none has one.
     */
    class Read(reads: List<RulesRead.Read>) : RequiredRules {
        private val reads = reads.toList()
        val ids: List<ContentId> = reads.flatMap { it.ids }.distinct().sortedBy { precedence(it.plugin) }

        fun written(id: ContentId): Yaml.Mapping? = reads.firstNotNullOfOrNull { it.written(id) }
    }

    /**
     * The rules cannot be read, for each of the [issues] of every plugin named that cannot, in the order named, an issue
     * two of them share (a requirement both have) told once.
     */
    class Refused(val issues: List<Issue>) : RequiredRules

    companion object {
        /** The rules the [reads] of the plugins a book names, in its order, make. */
        fun of(reads: List<RulesRead>): RequiredRules {
            val issues = reads.flatMap { read ->
                when (read) {
                    is RulesRead.Read -> emptyList()
                    is RulesRead.Unchosen -> read.issues
                    is RulesRead.Refused -> read.issues
                }
            }.distinct()
            return if (issues.isEmpty()) Read(reads.filterIsInstance<RulesRead.Read>()) else Refused(issues)
        }
    }
}
