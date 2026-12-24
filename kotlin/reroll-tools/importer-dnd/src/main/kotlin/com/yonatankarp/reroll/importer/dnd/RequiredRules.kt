package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.system.precedence
import com.yonatankarp.reroll.dnd.yaml.RulesRead
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Yaml

/**
 * The rules a book requires: the book's own rules plugin, where it has one yet, then several rules plugins, each read
 * with every plugin it requires, in the order the book names them, or why they cannot be read.
 */
internal sealed interface RequiredRules {
    /**
     * The [ids] of every plugin read, the book's [own] plugin's first, then the rest ranked as D&D ranks plugins
     * ([precedence]: the Player's Handbook, the Monster Manual and the Dungeon Master's Guide first, the SRD last), then
     * in the order read, each plugin's in its own rank and an id met again left where it was first met; and each entry
     * as its file writes it, [written], from the first plugin read that holds it. A name looked up among the ids meets
     * the best-ranked entry first, and a monster's spell is the first of its printings in this order with an
     * activation, or the first where none has one.
     */
    class Read(reads: List<RulesRead.Read>, own: PluginId? = null) : RequiredRules {
        private val reads = reads.toList()
        val ids: List<ContentId> = reads.flatMap { it.ids }.distinct().sortedBy { if (it.plugin == own) -1 else precedence(it.plugin) }

        fun written(id: ContentId): Yaml.Mapping? = reads.firstNotNullOfOrNull { it.written(id) }
    }

    /**
     * The rules cannot be read, for each of the [issues] of every plugin named that cannot, in the order named, an issue
     * two of them share (a requirement both have) told once.
     */
    class Refused(val issues: List<Issue>) : RequiredRules

    companion object {
        /** The rules the [reads] of the plugins a book names, in its order, make, its [own] plugin ranked first. */
        fun of(reads: List<RulesRead>, own: PluginId? = null): RequiredRules {
            val issues = reads.flatMap { read ->
                when (read) {
                    is RulesRead.Read -> emptyList()
                    is RulesRead.Unchosen -> read.issues
                    is RulesRead.Refused -> read.issues
                }
            }.distinct()
            return if (issues.isEmpty()) Read(reads.filterIsInstance<RulesRead.Read>(), own) else Refused(issues)
        }
    }
}
