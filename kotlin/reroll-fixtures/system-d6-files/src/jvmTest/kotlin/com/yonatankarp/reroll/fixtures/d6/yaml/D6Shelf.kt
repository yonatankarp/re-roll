package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6Entry
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import com.yonatankarp.reroll.yaml.run.YamlContentSource
import java.nio.file.Path

/** The repository, whose `kotlin/testing/d6` holds the d6 packs as they ship. */
internal val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** The root of the d6 packs in the repository. */
internal const val PACKS = "kotlin/testing/d6"

/** An adventure of d6 as its files read. */
internal typealias D6Adventure = Adventure<GainLuck, HasLuck, D6Check, D6Encounter>

/** What a run of d6 reads: its library of foes and tricks, and its adventures. */
internal typealias D6Content = Content<D6Entry, GainLuck, HasLuck, D6Check, D6Encounter>

/** The d6 adventures under [roots] of [storage], read through d6's own files and set out by [tables]. */
internal fun d6Adventures(storage: Path, vararg roots: String, tables: D6Tables = D6Tables()) =
    YamlContentSource(Folders(storage), roots.toList(), D6System.definition, D6Files, D6Files, tables::table)

/** The table [adventure] of the d6 packs is set out at. */
internal fun shippedTable(adventure: String): Table = when (val opened = d6Adventures(repository, PACKS).open(PluginId.of(adventure))) {
    is Opened.Ready -> opened.table
    is Opened.Refused -> error("Refused: ${opened.issues}")
}

/** What a run of [requested], a plugin under [root] of [storage], reads under d6. */
internal fun contentOf(storage: Path, root: String, requested: String): D6Content {
    val catalog = scanPlugins(Folders(storage), listOf(root))
    return when (val selection = Selection.of(catalog.installed, PluginId.of(requested), listOf(D6System.definition))) {
        is Selection.Selected -> readContent(Folders(storage), catalog, selection, D6Files, D6Files)
        is Selection.Refused -> error("Refused: ${selection.findings}")
    }
}

/** What the author of [adventure] is told when it is opened, or nothing when it opens. */
internal fun Path.told(adventure: String = "a"): List<Issue> = when (val opened = d6Adventures(this, "plugins").open(PluginId.of(adventure))) {
    is Opened.Ready -> emptyList()
    is Opened.Refused -> opened.issues
}

/** What plays for each of [ids] in a run of the adventure a in this storage. */
internal fun Path.playing(vararg ids: String): List<D6Entry?> = when (val read = contentOf(this, "plugins", "a")) {
    is Content.Read -> ids.map { read.library.entry(requireNotNull(ContentId.parse(it))) }
    is Content.Refused -> error("Refused: ${read.issues}")
}
