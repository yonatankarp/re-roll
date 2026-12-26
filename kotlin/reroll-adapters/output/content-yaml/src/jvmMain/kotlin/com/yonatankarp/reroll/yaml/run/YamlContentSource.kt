package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.play.Table
import com.yonatankarp.reroll.application.port.output.ContentSource
import com.yonatankarp.reroll.application.port.output.Opened
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.adventure.cardOf
import com.yonatankarp.reroll.yaml.art.covers
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.checkRoots
import com.yonatankarp.reroll.yaml.plugin.rootsOutside
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import com.yonatankarp.reroll.yaml.plugin.yamlAt

/**
 * The adventures in the plugins under the [roots] of [storage], played under one rule [system], whose content is read
 * through [files] and whose parts of an adventure through [story]. An adventure that opens is handed, with its id and
 * all the content of its run, to [table], which sets it out under the system, or refuses it for what the system finds
 * wrong with that content; whoever wires the source gives it, knowing the system's classes. Each adventure is set out
 * once, the first time it opens, so every run of it is played at the one table; one that cannot be played is read
 * again each time it is opened, from any thread, and every one is read again once the source is told to forget them. The roots are checked as the source is built, so a root that would read outside the
 * storage is refused before any adventure is listed or opened.
 */
class YamlContentSource<T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter>(
    private val storage: Folders,
    private val roots: List<String>,
    private val system: SystemDefinition,
    private val files: SystemFiles<T>,
    private val story: StoryFiles<E, P, C, N>,
    private val table: (PluginId, Adventure<E, P, C, N>, Content.Read<T, E, P, C, N>) -> Opened,
) : ContentSource {
    private val tables = mutableMapOf<PluginId, Table>()

    init {
        checkRoots(roots)
    }

    /**
     * The card of each adventure there is to play, from its `adventure.yaml` and its cover, the first a plugin's art
     * index names, in the order the scan met them. The plugins are scanned once for all of them.
     */
    override fun adventures(): List<AdventureCard> {
        val catalog = scanPlugins(storage, roots)
        val covers = covers(storage, catalog)
        return catalog.adventures.map { id ->
            val root = requireNotNull(catalog.plugin(id)) { "The adventure $id is not in the catalog" }.root
            cardOf(id, yamlAt(storage, "$root/adventure.yaml"), covers[id.value])
        }
    }

    /** The id of every plugin under the roots, of whatever kind, scanned afresh each time. */
    override fun plugins(): Set<PluginId> = scanPlugins(storage, roots).installed.map { it.id }.toSet()

    override fun rootsOutside(): List<String> = rootsOutside(storage, roots)

    /** Lets go of every adventure set out, so each is read afresh the next time it opens. */
    @Synchronized
    override fun forget() {
        tables.clear()
    }

    // One open at a time, from whatever thread asks: two at once would each read the adventure and set it out at a
    // table of its own, and the tables kept could be lost. shortcut: an adventure being read holds up opening another;
    // give each adventure its own lock if reading one ever takes long enough to be felt.
    @Synchronized
    override fun open(adventure: PluginId): Opened = tables[adventure]?.let(Opened::Ready) ?: read(adventure)

    // The run of [adventure]: refused for what choosing its plugins finds, then for what the scan found wrong with
    // them, with what reading their content finds after it, and for a plugin that is no adventure.
    private fun read(adventure: PluginId): Opened {
        val catalog = scanPlugins(storage, roots)
        val selected = when (val selection = Selection.of(catalog.installed, adventure, listOf(system))) {
            is Selection.Refused -> return Opened.Refused(selection.issues(catalog))
            is Selection.Selected -> selection
        }
        val scanned = catalog.issuesOf(selected.order.map { it.id })
        val content = when (val content = readContent(storage, catalog, selected, files, story)) {
            is Content.Refused -> return Opened.Refused(scanned + content.issues)
            is Content.Read -> content
        }
        val read = content.adventures[adventure]
        return when {
            scanned.isNotEmpty() -> Opened.Refused(scanned)
            read == null -> Opened.Refused(listOf(Issue(adventure.value, null, "Adventure \"$adventure\" is not loaded")))
            else -> table(adventure, read, content).also { opened ->
                when (opened) {
                    is Opened.Ready -> tables[adventure] = opened.table
                    is Opened.Refused -> Unit
                }
            }
        }
    }
}
