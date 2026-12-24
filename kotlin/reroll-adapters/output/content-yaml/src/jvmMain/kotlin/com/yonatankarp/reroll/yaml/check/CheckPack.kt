package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.plugin.PluginManifest
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.CoverageSystem
import com.yonatankarp.reroll.yaml.library.checkCoverage
import com.yonatankarp.reroll.yaml.library.checkManifests
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import com.yonatankarp.reroll.yaml.run.issues
import com.yonatankarp.reroll.yaml.run.issuesOf
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/** The folder of a root that holds world plugins, each in a folder named for its id. */
private const val WORLDS = "worlds"

/** The kind a world plugin's manifest names. */
private const val WORLD_KIND = "world"


/**
 * Checks every plugin under the [roots] of [storage] for a rule [system] whose content is read through [files] and
 * whose parts of an adventure through [story]: what the scan finds, then each plugin, by id, read with everything it
 * requires as a run of it would be, an adventure also handed to [bound] for what the system refuses in its content.
 * The files in a content folder of a kind the system knows of and does not read yet, one of [unread] or of a world
 * plugin's kinds, are left out of every run and told as not played yet; each of their entries, world plugins' among
 * them, is held to its kind's shape, and the places, pantheons and factions a world plugin's entries name to the entries
 * of that world and the worlds it requires. The pictures of the books every plugin's own
 * entries name, a lookup's among them, are there. Of a plugin that loads, its pictures are checked, the ids its own
 * entries of a folder not read name where [references] say are held by its run, of a plugin shipped with the game
 * every content id its own entries name held by its run too, and each of its
 * own entries is handed to [lint] for what the
 * system finds would play wrong. What a plugin's run tells of the plugins it requires is told once, the first time.
 * World plugins, those requiring one and the pieces of content not played yet are told as not played yet. Last, each
 * book's library is held to the entities of every plugin, world plugins' among them, as the system's [coverage] reads
 * them, and each book's manifest of items to its rules.
 */
fun <T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> checkPack(
    storage: Folders,
    roots: List<String>,
    system: SystemDefinition,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
    bound: (PluginId, Adventure<E, P, C, N>, Content.Read<T, E, P, C, N>) -> List<Issue>,
    unread: Map<String, UnreadKind>,
    references: List<UnreadReference>,
    lint: (Yaml) -> List<String>,
    coverage: CoverageSystem,
): PackReport {
    // World plugins are scanned, and told below as not played yet; their lore is checked on its own, never as a run.
    val met = scanPlugins(storage, roots).withoutWorlds()
    val unreadKinds = (unread + WORLD_UNREAD).filterKeys { it !in system.contentKinds }
    fun isUnplayed(file: String) = file.substringBefore('/', "") in unreadKinds
    val catalog = met.keeping { _, file -> !isUnplayed(file) }
    val worlds = foldersIn(storage, roots, WORLDS) { it.resolve("plugin.yaml").isRegularFile() }
    val found = linkedMapOf<Issue, PackFinding>()
    fun tell(finding: PackFinding) {
        found.putIfAbsent(finding.issue, finding)
    }
    catalog.findings.forEach { tell(PackFinding.Scanned(it)) }
    worlds.forEach { (name, folder) -> tell(PackFinding.WorldPlugin(name, folder)) }
    val checked = catalog.plugins.sortedBy { it.manifest.id.value }
    for (plugin in met.plugins) {
        plugin.files.filter(::isUnplayed).map { it.substringBefore('/') }.distinct()
            .forEach { tell(PackFinding.UnplayedFolder(plugin.manifest.id, "${plugin.root}/$it")) }
    }
    // Read as written, a plugin's own entries name the books' pictures whether or not its run can be read yet, world
    // plugins' and the world kinds' folders in other plugins included.
    for (plugin in met.plugins.sortedBy { it.manifest.id.value }) {
        bookPicturesOf(storage, plugin.manifest.id, plugin.root, plugin.files, system.contentKinds.keys + unreadKinds.keys).forEach(::tell)
    }
    val shelved = shelf(storage, roots).filter { it.kind == WORLD_KIND }.sortedBy { it.id }
    val unreadFiles = met.plugins.sortedBy { it.manifest.id.value }.map { UnreadFiles(it.manifest.id, it.root, it.files) } +
        shelved.mapNotNull { world -> PluginId.parse(world.id)?.let { UnreadFiles(it, world.root, world.files) } }
    unreadShapesOf(storage, unreadFiles, unreadKinds).forEach(::tell)
    val unreadIds = unreadIdsOf(storage, unreadFiles, unreadKinds)
    worldLinksOf(storage, shelved).forEach(::tell)
    for (world in shelved) {
        val id = PluginId.parse(world.id) ?: continue
        bookPicturesOf(storage, id, world.root, world.files, WORLD_UNREAD.keys).forEach(::tell)
    }
    val worldIds = worlds.map { it.first }.toSet()
    val ids = catalog.plugins.map { it.manifest.id.value }.toSet() + worldIds
    // World plugins' lore is read by no rule system, so a plugin is checked as if it did not require one: told once
    // for each world plugin it requires, and its own content read with everything else it requires.
    for (plugin in checked) {
        plugin.manifest.requires.filter { it.plugin.value in worldIds }.forEach { tell(PackFinding.NeedsWorld(plugin.manifest.id, it.plugin)) }
    }
    val installed = catalog.installed.map { manifest ->
        PluginManifest(manifest.id, manifest.version, manifest.sdk, manifest.system, manifest.requires.filter { it.plugin.value !in worldIds }, manifest.distribution)
    }
    for (plugin in checked) {
        val id = plugin.manifest.id
        val selected = when (val selection = Selection.of(installed, id, listOf(system))) {
            is Selection.Refused -> {
                selection.issues(catalog, selection.findings).forEach { tell(PackFinding.Refused(it)) }
                continue
            }
            is Selection.Selected -> selection
        }
        val scanned = catalog.issuesOf(selected.order.map { it.id })
        scanned.forEach { tell(PackFinding.Refused(it)) }
        val content = when (val content = readContent(storage, catalog, selected, files, story)) {
            is Content.Refused -> {
                content.issues.forEach { tell(PackFinding.Refused(it)) }
                continue
            }
            is Content.Read -> content
        }
        content.notPlayed.forEach { tell(PackFinding.Piece(it)) }
        if (scanned.isNotEmpty()) continue
        val adventure = content.adventures[id]
        if (plugin.folder == KindFolder.Adventures && adventure != null) {
            val refused = bound(id, adventure, content)
            refused.forEach { tell(PackFinding.Refused(it)) }
            if (refused.isNotEmpty()) continue
        }
        artOf(storage, plugin, content, ids).forEach(::tell)
        val heldUnread = selected.order.flatMap { unreadIds[it.id].orEmpty() }.toSet()
        referencesOf(storage, met.plugin(id) ?: plugin, content, heldUnread, references).forEach(::tell)
        shippedReferencesOf(storage, plugin, content, system.contentKinds.keys).forEach(::tell)
        lintOf(storage, plugin, system, lint).forEach(::tell)
    }
    val covered = checkCoverage(storage, roots, coverage)
    val manifests = if (covered.books.isEmpty()) null else checkManifests(storage, roots, covered)
    return PackReport(checked.map { it.manifest.id }, found.values.toList(), covered, manifests)
}

// What the system finds would play wrong in each of [plugin]'s own entries, file by file, item by item.
private fun lintOf(storage: Folders, plugin: Catalog.Plugin, system: SystemDefinition, lint: (Yaml) -> List<String>): List<PackFinding> {
    val id = plugin.manifest.id
    return plugin.files.filter { it.substringBefore('/', "") in system.contentKinds && it.endsWith(".yaml") }.flatMap { file ->
        yamlAt(storage, "${plugin.root}/$file")?.sequence().orEmpty().flatMap { item ->
            val entry = item.mapping()?.get("id")?.text()?.takeIf { it.startsWith("$id:") }
            if (entry == null) emptyList() else lint(item).map { PackFinding.Lint(id, entry, it) }
        }
    }
}

// Each folder in [kind] under [roots] of [storage] that [holds] something, by its name and its path, in order of name.
// A root that leads outside the storage is not read, as the scan reads none of its plugins.
private fun foldersIn(storage: Folders, roots: List<String>, kind: String, holds: (Path) -> Boolean): List<Pair<String, String>> =
    roots.flatMap { root ->
        val (folder, inside) = storage.locate("$root/$kind")
        if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) emptyList()
        else folder.listDirectoryEntries().filter { it.isDirectory() && holds(it) }.map { it.name }.sorted().map { it to "$root/$kind/$it" }
    }
