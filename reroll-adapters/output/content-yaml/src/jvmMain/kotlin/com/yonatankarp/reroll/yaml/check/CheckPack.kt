package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.application.port.input.library.BookSection
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.Distribution
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.adventure.SceneLinks
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.SystemFiles
import com.yonatankarp.reroll.yaml.content.UnreadKind
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.library.BookSections
import com.yonatankarp.reroll.yaml.library.CoverageSystem
import com.yonatankarp.reroll.yaml.library.FolderLibrary
import com.yonatankarp.reroll.yaml.library.adventureNpcs
import com.yonatankarp.reroll.yaml.library.checkCoverage
import com.yonatankarp.reroll.yaml.library.checkManifests
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import com.yonatankarp.reroll.yaml.run.issues
import com.yonatankarp.reroll.yaml.run.issuesOf
import kotlin.io.path.name

/** The kind a world plugin's manifest names. */
private const val WORLD_KIND = "world"

/**
 * Checks every plugin under the [roots] of [storage] for a rule [system] whose content is read through [files] and
 * whose parts of an adventure through [story]: what the scan finds, then each plugin but a world plugin, by id, read
 * with everything it requires, world plugins among them, as a run of it would be, an adventure also handed to [bound] for what the system refuses in its content
 * and, where it is bound, the headings each scene links, the system's own among them.
 * A shipped adventure that names no licence is told.
 * The files in a content folder of a kind the system knows of and does not read yet, one of [unread] or of a world
 * plugin's kinds, are told as not played yet, and read by each run as the game's run reads them: left out where
 * [files] leave the folder unread, and refusing the run where they do not; each of their entries, world plugins' among
 * them, is held to its kind's shape, and the places, pantheons and factions a world plugin's entries name to the entries
 * of that world and the worlds it requires. The pictures of the books every plugin's own
 * entries name, a lookup's among them, are there. Of a plugin that loads, its pictures are checked, the ids its own
 * entries of a folder not read name where [references] say are held by its run, of a plugin shipped with the game
 * every content id its own entries name held by its run too, and each of its
 * own entries is handed to [lint] for what the
 * system finds would play wrong. What a plugin's run tells of the plugins it requires is told once, the first time.
 * The pieces of content not played yet are told as not played yet. Each book a rules plugin ships in its `library`
 * folder is opened, and each entry of its index held to a section of the book that can be read. Last, each
 * book's library is held to the entities of every plugin, world plugins' among them, as the system's [coverage] reads
 * them, and each book's manifest of items to its rules. Before those, the books' own art indexes are checked as a
 * plugin's are, against what any run loads and every adventure's npcs.
 */
fun <T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> checkPack(
    storage: Folders,
    roots: List<String>,
    system: SystemDefinition,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
    bound: (PluginId, Adventure<E, P, C, N>, Content.Read<T, E, P, C, N>) -> RunBound<C>,
    unread: Map<String, UnreadKind>,
    references: List<UnreadReference>,
    lint: (Yaml) -> List<String>,
    coverage: CoverageSystem,
): PackReport {
    val met = scanPlugins(storage, roots)
    // The books as the game opens them: where a link leads now, its heading, then its text (#276).
    val sections = BookSections.under(storage, roots)
    val library = FolderLibrary(storage, roots)
    val unreadKinds = (unread + WORLD_UNREAD).filterKeys { it !in system.contentKinds }
    fun isUnplayed(file: String) = file.substringBefore('/', "") in unreadKinds
    // Each run reads every file, as the game's does: a folder its system's files neither read nor leave out refuses it.
    val catalog = met
    val found = linkedMapOf<Issue, PackFinding>()
    fun tell(finding: PackFinding) {
        found.putIfAbsent(finding.issue, finding)
    }
    catalog.findings.forEach { tell(PackFinding.Scanned(it)) }
    // A shipped adventure is passed on, so it names its licence; a private one is the owner's own and need not (#321).
    catalog.plugins.filter { it.folder == KindFolder.Adventures && it.manifest.distribution == Distribution.Shipped && it.licence == null }
        .forEach { tell(PackFinding.NoLicence(it.manifest.id, "${it.root}/plugin.yaml")) }
    // A world plugin is no run of its own, as it names no rule system: it is read with each plugin that requires it.
    val checked = catalog.plugins.filter { it.folder != KindFolder.Worlds }.sortedBy { it.manifest.id.value }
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
    val unreadFiles = met.plugins.sortedBy { it.manifest.id.value }.map { UnreadFiles(it.manifest.id, it.root, it.files) }
    unreadShapesOf(storage, unreadFiles, unreadKinds).forEach(::tell)
    val unreadIds = unreadIdsOf(storage, unreadFiles, unreadKinds)
    worldLinksOf(storage, shelved).forEach(::tell)
    val ids = catalog.plugins.map { it.manifest.id.value }.toSet()
    val npcs = adventureNpcs(storage, roots, emptyMap()).map { it.id }.toSet()
    val bookArt = BookArtCheck(storage, roots)
    for (plugin in checked) {
        val id = plugin.manifest.id
        val selected = when (val selection = Selection.of(catalog.installed, id, listOf(system))) {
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
        bookArt.hold(content)
        if (scanned.isNotEmpty()) continue
        val adventure = content.adventures[id]
        var fighters = emptySet<String>()
        if (plugin.folder == KindFolder.Adventures && adventure != null) {
            val linked = when (val run = bound(id, adventure, content)) {
                is RunBound.Refused -> {
                    run.issues.forEach { tell(PackFinding.Refused(it)) }
                    continue
                }
                is RunBound.Linking -> run.linked.also { fighters = run.fighters }
            }
            linksToNoSection(id, plugin.root, content.links[id].orEmpty(), linked, sections, library).forEach(::tell)
        }
        artOf(storage, plugin, content, ids, npcs, fighters).forEach(::tell)
        val heldUnread = selected.order.flatMap { unreadIds[it.id].orEmpty() }.toSet()
        referencesOf(storage, met.plugin(id) ?: plugin, content, heldUnread, references).forEach(::tell)
        shippedReferencesOf(storage, plugin, content, system.contentKinds.keys).forEach(::tell)
        lintOf(storage, plugin, system, lint).forEach(::tell)
    }
    bookArt.findings(npcs).forEach(::tell)
    library.shippedFaults().forEach { tell(PackFinding.LibraryBroken(it)) }
    val covered = checkCoverage(storage, roots, coverage)
    val manifests = if (covered.books.isEmpty()) null else checkManifests(storage, roots, covered)
    return PackReport(checked.map { it.manifest.id }, found.values.toList(), covered, manifests)
}

// Each heading a scene of the adventure [id] at [root] links for its DM, as the rule system's [linked] gives them, its
// NPCs', encounters' and the system's own among them, that the game cannot open: led nowhere by its book's record,
// printed by no heading of its file, a fragment naming no read-aloud box or no notes of it, or with no text to read.
private fun <C : Check> linksToNoSection(
    id: PluginId,
    root: String,
    links: Map<Scene.Id, SceneLinks<C>>,
    linked: (SceneLinks<C>) -> List<String>,
    sections: BookSections,
    library: FolderLibrary,
): List<PackFinding> =
    links.flatMap { (scene, links) ->
        linked(links).distinct().mapNotNull { link ->
            val at = sections.resolve(link)
            val heading = at?.let(sections::heading)
            val section = heading?.let { BookSection(at.substringBefore('/'), at.substringAfter('/'), it) }
            val fragmentFault = section?.let { library.fragmentFault(it.book, it.file, it.anchor) }
            val why = when {
                at == null -> "no book's record of section ids leads it to a heading"
                section == null -> "its book's file prints no heading of it"
                fragmentFault != null -> fragmentFault
                library.text(section.book, section.file, section.anchor) == null -> "its book's library cannot read its section"
                else -> return@mapNotNull null
            }
            PackFinding.LinkToNoSection(id, root, "$scene", link, why)
        }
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
