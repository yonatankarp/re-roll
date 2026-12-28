package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.kernel.check.Check
import com.yonatankarp.reroll.kernel.content.ContentEntry
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.ContentKind
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.library.Library
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.yaml.adventure.SceneLinks
import com.yonatankarp.reroll.yaml.adventure.StoryFile
import com.yonatankarp.reroll.yaml.adventure.StoryFiles
import com.yonatankarp.reroll.yaml.adventure.StoryRead
import com.yonatankarp.reroll.yaml.adventure.presentationOf
import com.yonatankarp.reroll.yaml.adventure.readAdventure
import com.yonatankarp.reroll.yaml.art.borrowingNone
import com.yonatankarp.reroll.yaml.art.chapters
import com.yonatankarp.reroll.yaml.art.classPictures
import com.yonatankarp.reroll.yaml.art.people
import com.yonatankarp.reroll.yaml.art.tokens
import com.yonatankarp.reroll.yaml.library.WORLD_KINDS
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.extensionOf
import com.yonatankarp.reroll.yaml.plugin.fileText
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt

private const val YAML = ".yaml"
private const val MANIFEST = "plugin.yaml"

// An adventure's pictures, and the clips that read its scenes aloud, are not content.
private val NOT_CONTENT_OF_AN_ADVENTURE = setOf("assets", "narration")

// A rules plugin's pictures, such as the icons its classes are shown by, are not content either.
private const val ASSETS = "assets"

// A rules plugin's book library, the text its rules are read in, is not content.
private const val LIBRARY = "library"

/**
 * The content of the run [selected], chosen from [catalog]'s plugins, in [storage]: the entries in the files of each
 * plugin's content folders, read through [files] and put together by the library, and each adventure plugin's
 * adventure, from the story files in its own folder, its rule system's parts read through [story]. Plugins are read
 * in the order they load, each one's files in the order the scan listed them, and each file's items in the order
 * written; an adventure is put together once its plugin's files are read, and the content it names is held to what
 * its plugin may name. An item that plays as another entry is read last, once every plugin is, as a [Twin], and after
 * it each entry the system makes for content named and declared nowhere, as a version of an item. Once the entries
 * that play are known, each adventure's encounters are weighed against them through [story], and what of them is not
 * played yet is told after everything else. What is wrong with
 * the precedence the plugins' manifests set is told before all that reading the files finds. A world plugin's lore,
 * a rules plugin's library and pictures, and the folders of a rules plugin the system leaves unread
 * ([SystemFiles.leftUnread]), are read by no rule system, so
 * they are not read here: only a folder of a world plugin that holds no world kind is told.
 */
fun <T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter> readContent(
    storage: Folders,
    catalog: Catalog,
    selected: Selection.Selected,
    files: SystemFiles<T>,
    story: StoryFiles<E, P, C, N>,
): Content<T, E, P, C, N> {
    val precedence = Precedence.of(catalog, selected, files)
    val told = mutableListOf<Told<T>>()
    val twins = mutableListOf<Twin>()
    val places = mutableMapOf<ContentId, Int>()
    val named = linkedMapOf<PluginId, List<ContentId>>()
    val adventures = linkedMapOf<PluginId, Adventure<E, P, C, N>>()
    val presentations = linkedMapOf<PluginId, Presentation>()
    val links = linkedMapOf<PluginId, Map<Scene.Id, SceneLinks<C>>>()
    val encounters = linkedMapOf<PluginId, Pair<String, List<N>>>()
    val notPlayed = mutableListOf<Content.NotPlayed>()
    val chapters = chapters(storage, catalog.plugins)
    val stats = linkedMapOf<ContentId, ContentId>()
    for (manifest in selected.order) {
        val plugin = requireNotNull(catalog.plugin(manifest.id)) { "The plugin ${manifest.id} is not in the catalog" }
        val documents = linkedMapOf<StoryFile, Yaml?>()
        val own = plugin.files.flatMap { file -> told(storage, plugin, file, selected.system, files, documents, twins, places) }
        told += own
        notPlayed += notPlayedOf(own)
        if (plugin.folder != KindFolder.Adventures) continue
        val read = readAdventure(documents, plugin.files.toSet(), selected.system, story, manifest.id.value)
        stats += npcStats(manifest.id, documents[StoryFile.Npcs])
        named[manifest.id] = read.references
        when (read) {
            is StoryRead.Built -> {
                adventures[manifest.id] = read.adventure
                presentations[manifest.id] = presentationOf(plugin.root, read.scenes, chapters, manifest.id.value)
                links[manifest.id] = read.links
                encounters[manifest.id] = "${plugin.root}/${StoryFile.Encounters.fileName}" to read.encounters
                notPlayed += read.notPlayed.map {
                    Content.NotPlayed.of(manifest.id, "${plugin.root}/${it.file.fileName}", it.piece)
                }
            }
            is StoryRead.Refused ->
                told += read.findings.map { Told.InStory(manifest.id, "${plugin.root}/${it.file.fileName}", it) }
        }
    }
    val twinsTold = twinsRead(twins, told, selected, files)
    told += twinsTold
    notPlayed += notPlayedOf(twinsTold)
    val derivedTold = derivedRead(told, named, precedence, selected.system.contentKinds, files) { places[it] }
    told += derivedTold
    notPlayed += notPlayedOf(derivedTold)
    val handed = told.mapNotNull { each ->
        when (each) {
            is Told.Handed -> each
            is Told.Found -> null
        }
    }
    val declared = handed.groupBy({ it.plugin }, { it.entry })
    val run = selected.order.mapNotNull { catalog.plugin(it.id) }
    val tokens = tokens(storage, run)
    // The plugin asked for loads last, after all it requires, so an adventure it requires lists nobody in its fights.
    val borrowingNone = borrowingNone(storage, run.last())
    return when (val library = Library.of(selected, declared, named)) {
        is Library.Result.Built -> {
            val issues = precedence.issues + issuesOf(told, emptyList())
            val entries = entriesOf(library.library, handed.filterNot { it in derivedTold }, precedence)
            val derived = entriesOf(library.library, handed.filter { it in derivedTold }, precedence)
            notPlayed += weighed(encounters, entries + derived, story)
            if (issues.isNotEmpty()) Content.Refused(issues)
            else Content.Read(
                library.library, adventures, presentations,
                tokens, portraits(people(storage, run), stats.filterKeys { "$it" !in borrowingNone }, tokens),
                selected.order.mapNotNull { catalog.plugin(it.id) }.associate { it.manifest.id to it.root },
                entries, derived, notPlayed,
                { stampsOf(storage, catalog, selected.order) },
                { creditsOf(storage, catalog, selected.order) },
                links,
                classPictures(storage, run),
                borrowingNone,
                encounters.mapValues { it.value.second },
            ) { folder -> unreadHeadings(storage, selected.order.mapNotNull { catalog.plugin(it.id) }, files, folder) }
        }
        is Library.Result.Refused -> Content.Refused(precedence.issues + issuesOf(told, library.findings))
    }
}

// The id of the monster each npc of the adventure [plugin]'s [npcs] file plays as, by the npc's id, `<adventure>:npc/<id>`.
private fun npcStats(plugin: PluginId, npcs: Yaml?): Map<ContentId, ContentId> =
    npcs?.sequence().orEmpty().mapNotNull { it.mapping() }.mapNotNull { npc ->
        val id = npc["id"]?.text()?.let { ContentId.parse("$plugin:npc/$it") }
        val stats = npc["statsId"]?.text()?.let(ContentId::parse)
        if (id == null || stats == null) null else id to stats
    }.toMap()

/**
 * The picture each person shows: the one the art indexes give them in [people], else, for an npc whose [stats] are a
 * monster's, that monster's token from [tokens]; none for anyone else.
 */
internal fun portraits(people: Map<ContentId, PicturePath>, stats: Map<ContentId, ContentId>, tokens: Map<ContentId, PicturePath>): Map<ContentId, PicturePath> =
    stats.mapNotNull { (npc, monster) -> tokens[monster]?.let { npc to it } }.toMap() + people

// The library headings of each entry, by id, in the [folder] of the [plugins] that are rules plugins, when the system
// leaves that folder unread: as each file writes them, the plugins in the order they load, an id met again keeping its
// first. An item with no id, or a file that is no YAML, gives none: the scan and the shelf's check tell those.
private fun unreadHeadings(storage: Folders, plugins: List<Catalog.Plugin>, files: SystemFiles<*>, folder: String): Map<ContentId, List<String>> {
    if (folder !in files.leftUnread) return emptyMap()
    val found = linkedMapOf<ContentId, List<String>>()
    for (plugin in plugins.filter { it.folder == KindFolder.Rules }) {
        for (file in plugin.files.filter { it.startsWith("$folder/") && it.endsWith(YAML) }) {
            val written = yamlAt(storage, "${plugin.root}/$file") ?: continue
            for (item in written.sequence() ?: listOf(written)) {
                val entry = item.mapping() ?: continue
                val id = entry["id"]?.text()?.let(ContentId::parse) ?: continue
                found.putIfAbsent(id, entry["library"]?.sequence().orEmpty().mapNotNull { it.text() })
            }
        }
    }
    return found
}

// Each piece not played yet of each adventure's [encounters], held in its file, once [story] weighs it against the
// [entries] the run plays, at its place in the file.
private fun <N : Encounter> weighed(
    encounters: Map<PluginId, Pair<String, List<N>>>,
    entries: List<ContentEntry>,
    story: StoryFiles<*, *, *, N>,
): List<Content.NotPlayed> {
    val byId = entries.associateBy { it.id }
    return encounters.flatMap { (plugin, held) ->
        val (file, each) = held
        each.flatMapIndexed { place, encounter ->
            story.weighed(encounter, byId::get).map { Content.NotPlayed.of(plugin, file, it.within("$place")) }
        }
    }
}

// Each piece not played yet of the entries [told] hands over, in their order, each in its own file.
private fun notPlayedOf(told: List<Told<*>>): List<Content.NotPlayed> = told.flatMap { each ->
    when (each) {
        is Told.Handed -> each.notPlayed.map { Content.NotPlayed.of(each.plugin, each.file, it) }
        is Told.Found -> emptyList()
    }
}

// The entries of [library] that play under their own ids, out of those [handed] to it, by [precedence] and then by id.
// An entry another replaces is not the one its library gives for its id.
private fun <T : ContentEntry> entriesOf(
    library: Library<T>,
    handed: List<Told.Handed<T>>,
    precedence: Precedence,
): List<T> {
    val rank = precedence.order.withIndex().associate { (place, plugin) -> plugin to place }
    return handed.map { it.entry }
        .filter { library.entry(it.id) === it }
        .sortedWith(compareBy({ rank.getValue(it.id.plugin) }, { "${it.id}" }))
}

// What one file of [plugin] gives: its entries, or what is wrong with it. A story file of an adventure is read into
// [documents], null where it cannot be read, an item that plays as another entry into [twins], and the place of each
// item in its file, by the id it writes, into [places].
private fun <T : ContentEntry> told(
    storage: Folders,
    plugin: Catalog.Plugin,
    file: String,
    system: SystemDefinition,
    files: SystemFiles<T>,
    documents: MutableMap<StoryFile, Yaml?>,
    twins: MutableList<Twin>,
    places: MutableMap<ContentId, Int>,
): List<Told<T>> {
    val folder = file.substringBefore('/', missingDelimiterValue = "")
    val path = "${plugin.root}/$file"
    val id = plugin.manifest.id
    val kind = system.contentKinds[folder]
    val adventure = plugin.folder == KindFolder.Adventures
    return when {
        folder.isEmpty() -> {
            if (file == MANIFEST || extensionOf(file) != YAML) return emptyList()
            val story = StoryFile.named(file)?.takeIf { adventure } ?: return listOf(Told.UnknownFile(id, path))
            val found = mutableListOf<Told.Found>()
            documents[story] = yamlOf(storage, path, id, found)
            found
        }
        adventure && folder in NOT_CONTENT_OF_AN_ADVENTURE -> emptyList()
        kind == null && plugin.folder == KindFolder.Rules && (folder == LIBRARY || folder == ASSETS) -> emptyList()
        plugin.folder == KindFolder.Worlds ->
            if (folder in WORLD_KINDS) emptyList() else listOf(Told.UnknownFolder(id, path, folder, system.id))
        plugin.folder == KindFolder.Rules && folder in files.leftUnread -> emptyList()
        kind == null -> listOf(Told.UnknownFolder(id, path, folder, system.id))
        extensionOf(file) != YAML -> listOf(Told.NotYaml(id, path))
        else -> items(storage, plugin, path, folder, kind, files, twins, places)
    }
}

// The YAML of the file at [path], or null when there is none: a symlink that leads nowhere, which the scan has told,
// or a file that cannot be read, which is [found].
private fun yamlOf(storage: Folders, path: String, plugin: PluginId, found: MutableList<Told.Found>): Yaml? {
    val text = when (val read = fileText(storage, path)) {
        FileText.Missing -> return null
        is FileText.Failed -> return null.also { found += Told.Unreadable(plugin, path, read.reason) }
        is FileText.Read -> read.text
    }
    return when (val document = YamlDocument.of(text)) {
        is YamlDocument.Read -> document.yaml
        is YamlDocument.Unreadable -> null.also { found += Told.Unreadable(plugin, path, document.reason) }
    }
}

// The entries of one content file, or why it has none; an item that plays as another, written as text, is put in
// [twins] to be read last; each item's place in the file is put in [places] under the id it writes, the first kept.
private fun <T : ContentEntry> items(
    storage: Folders,
    plugin: Catalog.Plugin,
    path: String,
    folder: String,
    kind: ContentKind,
    files: SystemFiles<T>,
    twins: MutableList<Twin>,
    places: MutableMap<ContentId, Int>,
): List<Told<T>> {
    val id = plugin.manifest.id
    val found = mutableListOf<Told.Found>()
    val yaml = yamlOf(storage, path, id, found) ?: return found
    val items = yaml.sequence() ?: return listOf(Told.NotAList(id, path))
    return items.flatMapIndexed { place, item ->
        val written = item.mapping()
        written?.get("id")?.text()?.let(ContentId::parse)?.let { places.putIfAbsent(it, place) }
        val playsAs = written?.get("playsAs")?.text()
        if (written != null && playsAs != null) {
            twins += Twin(id, path, folder, kind, place, written, playsAs)
            emptyList()
        } else {
            toldOf(files, id, path, folder, kind, place, item)
        }
    }
}
