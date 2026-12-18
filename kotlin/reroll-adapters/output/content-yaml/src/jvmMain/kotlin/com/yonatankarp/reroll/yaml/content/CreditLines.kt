package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.yaml.art.CREDITS
import com.yonatankarp.reroll.yaml.art.Credits
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.yamlAt

/**
 * The credit each plugin of [order], in [catalog], in [storage], asks to be given, plugin by plugin: its manifest's
 * attribution, then a line for each picture or sound its credits name, in the order they name them. Credits that
 * cannot be read lose only their own plugin's lines.
 */
internal fun creditsOf(storage: Folders, catalog: Catalog, order: List<PluginManifest>): List<String> = order.flatMap { manifest ->
    val plugin = requireNotNull(catalog.plugin(manifest.id)) { "The plugin ${manifest.id} is not in the catalog" }
    val credited = if (CREDITS !in plugin.files) emptyList() else when (val read = Credits.of(yamlAt(storage, "${plugin.root}/$CREDITS"))) {
        is Credits.Read -> read.credits.map { it.line }
        is Credits.Malformed -> emptyList()
    }
    listOfNotNull(plugin.attribution) + credited
}
