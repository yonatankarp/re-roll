package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.KindFolder

/**
 * The plugins of a run in the [order] their entries win where they share a name, highest first, and what is wrong
 * with the precedence their manifests set, as its author is told it: [issues], each of no file.
 */
internal class Precedence(order: List<PluginId>, issues: List<Issue>) {
    val order: List<PluginId> = order.toList()
    val issues: List<Issue> = issues.toList()

    companion object {
        /**
         * The precedence of the run [selected], its plugins' manifests out of [catalog]: the adventure played first,
         * then each plugin its manifest's `precedence` names that the run loads, as written and each once, then the
         * rest by [files]' rank and then by id. A rules plugin that sets a precedence is told so, in the order the
         * plugins load, and then each plugin the adventure's precedence names that the run does not load, in order.
         */
        fun of(catalog: Catalog, selected: Selection.Selected, files: SystemFiles<*>): Precedence {
            val plugins = selected.order.map { requireNotNull(catalog.plugin(it.id)) { "${it.id} is not in the catalog" } }
            val loaded = plugins.map { it.manifest.id }
            val issues = plugins.filter { it.folder == KindFolder.Rules && it.precedence != null }
                .map { Issue(it.manifest.id.value, null, "only an adventure can set precedence") }
                .toMutableList()
            // The plugin a run is chosen for loads last, after all it requires.
            val played = plugins.last().takeIf { it.folder == KindFolder.Adventures }
            val first = mutableListOf<PluginId>()
            if (played != null) {
                val adventure = played.manifest.id
                first += adventure
                for (named in played.precedence.orEmpty()) {
                    if (named in loaded) first += named
                    else issues += Issue(adventure.value, null, "precedence names \"$named\", which this run doesn't load")
                }
            }
            val rest = loaded.filter { it !in first }.sortedWith(compareBy({ files.rank(it) }, { it.value }))
            return Precedence(first.distinct() + rest, issues)
        }
    }
}
