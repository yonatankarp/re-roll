package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.art.CREDITS
import com.yonatankarp.reroll.yaml.art.Credits
import com.yonatankarp.reroll.yaml.art.NO_BORROWED_PICTURE
import com.yonatankarp.reroll.yaml.art.borrowingNone
import com.yonatankarp.reroll.yaml.art.entriesOf
import com.yonatankarp.reroll.yaml.art.faceIn
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Catalog
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.KindFolder
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt

private const val ART_INDEX = "assets/index.json"
private const val ASSETS = "assets/"
internal val PICTURE = Regex("""\.(png|jpe?g|webp|gif)$""", RegexOption.IGNORE_CASE)

/**
 * What is wrong with the pictures of a [plugin] that loaded, its run's [content] read: its art index names files it
 * holds, pictures, plugins among those [installed], scenes loaded, content loaded and people, each of the [npcs] or
 * content loaded, as a pregen, and heroes of classes and species loaded, each face in its picture, and no id in two of its entries, and those it
 * lists as borrowing no picture are npcs of the adventure or among the [fighters] its encounters field; each scene's art
 * is a picture;
 * every picture an encounter names is there; and a shipped plugin credits each picture and sound it holds, and only
 * those, in its credits.
 */
internal fun artOf(
    storage: Folders,
    plugin: Catalog.Plugin,
    content: Content.Read<*, *, *, *, *>,
    installed: Set<String>,
    npcs: Set<String>,
    fighters: Set<String>,
): List<PackFinding> {
    val id = plugin.manifest.id
    val files = plugin.files.toSet()
    val found = mutableListOf<PackFinding>()
    if (ART_INDEX in files) found += indexed(storage, plugin, content, installed, npcs) + borrowers(storage, plugin, npcs, fighters)
    if (plugin.folder == KindFolder.Adventures) {
        for (scene in yamlAt(storage, "${plugin.root}/scenes.yaml")?.sequence().orEmpty().mapNotNull { it.mapping() }) {
            val art = scene["art"]?.text() ?: continue
            if (!PICTURE.containsMatchIn(art)) found += PackFinding.SceneArtNotAPicture(id, "${plugin.root}/$art", scene["id"]?.text().orEmpty())
        }
        val named = linkedSetOf<String>()
        yamlAt(storage, "${plugin.root}/encounters.yaml")?.let { collect(it, named) }
        found += named.filter { it !in files }.map { PackFinding.EncounterPictureMissing(id, "${plugin.root}/$it") }
    }
    if (yamlAt(storage, "${plugin.root}/plugin.yaml")?.mapping()?.get("distribution")?.text() == "shipped") {
        found += credits(storage, plugin, files)
    }
    return found
}

// What is wrong with the entries of the plugin's art index.
private fun indexed(
    storage: Folders,
    plugin: Catalog.Plugin,
    content: Content.Read<*, *, *, *, *>,
    installed: Set<String>,
    npcs: Set<String>,
): List<PackFinding> {
    val id = plugin.manifest.id
    val file = "${plugin.root}/$ART_INDEX"
    val entries = entriesOf(yamlAt(storage, file)) ?: return listOf(PackFinding.IndexNotAList(id, file))
    return shownTwice(id.value, file, entries) + entries.flatMap { entry ->
        val picture = requireNotNull(entry["file"]?.text())
        val found = mutableListOf<PackFinding>()
        if ("$ASSETS$picture" !in plugin.files) found += PackFinding.NoSuchPicture(id, file, picture)
        else if (!PICTURE.containsMatchIn(picture)) found += PackFinding.NotAPicture(id, file, picture)
        for (covered in names(entry["cover"])) if (covered !in installed) found += PackFinding.CoverOfNoPlugin(id, file, picture, covered)
        for (chapter in names(entry["chapter"])) {
            val parts = chapter.split(":")
            val scenes = PluginId.parse(parts[0])?.let { content.adventures[it] }?.sceneIds.orEmpty()
            if (scenes.none { "$it" == parts.getOrNull(1) }) found += PackFinding.ChapterOfNoScene(id, file, picture, chapter)
        }
        for (shown in listOfNotNull(entry["monster"]?.text()) + names(entry["items"])) {
            if (ContentId.parse(shown)?.let { content.library.entry(it) } == null) found += PackFinding.NotLoadedContent(id, file, picture, shown)
        }
        found += people(id.value, file, picture, entry, npcs, { content.library.entry(it) != null }) { PackFinding.NotLoadedContent(id, file, picture, it) }
        found += heroes(id.value, file, picture, entry) { content.library.entry(it) != null }
        found += face(id.value, file, picture, entry)
        found
    }
}

// What is wrong with those the adventure's art index lists as borrowing no picture: an npc that is none of the adventure's
// own among the [npcs], or anyone else who is none of the [fighters].
private fun borrowers(storage: Folders, plugin: Catalog.Plugin, npcs: Set<String>, fighters: Set<String>): List<PackFinding> {
    val id = plugin.manifest.id
    val file = "${plugin.root}/$ART_INDEX"
    val listed = borrowingNone(yamlAt(storage, file))
    return listed.mapNotNull { who ->
        val person = ContentId.parse(who)?.takeIf { it.kind == NPC }
        when {
            person == null -> if (who in fighters) null else PackFinding.NoSuchFighter(id, file, who)
            person.plugin == id && who in npcs -> null
            else -> PackFinding.NoSuchNpc(id.value, file, NO_BORROWED_PICTURE, who)
        }
    }
}

internal fun names(list: Yaml?): List<String> = list?.sequence().orEmpty().mapNotNull { it.text() }

// The ids an entry of an art index shows: its monster, its items and its people.
internal fun shownBy(entry: Yaml.Mapping): List<String> = listOfNotNull(entry["monster"]?.text()) + names(entry["items"]) + names(entry["people"])

// Each id more than one of the [entries] of the art index [file] of [owner] shows, with the pictures of those entries.
internal fun shownTwice(owner: String, file: String, entries: List<Yaml.Mapping>): List<PackFinding> =
    entries.flatMap { entry -> shownBy(entry).distinct().map { it to requireNotNull(entry["file"]?.text()) } }
        .groupBy({ it.first }, { it.second }).filterValues { it.size > 1 }
        .map { (shown, pictures) -> PackFinding.ShownTwice(owner, file, shown, pictures) }

// What is wrong with the people the [entry] of the art index [file] of [owner] shows by its [picture]: an npc
// (`<adventure>:npc/<id>`) none of the [npcs], or anyone else, as a pregen, no content [loaded] (told by [notLoaded]).
internal fun people(
    owner: String,
    file: String,
    picture: String,
    entry: Yaml.Mapping,
    npcs: Set<String>,
    loaded: (ContentId) -> Boolean,
    notLoaded: (String) -> PackFinding,
): List<PackFinding> = names(entry["people"]).mapNotNull { person ->
    val id = ContentId.parse(person)
    when {
        id?.kind == NPC -> if (person in npcs) null else PackFinding.NoSuchNpc(owner, file, picture, person)
        id != null && loaded(id) -> null
        else -> notLoaded(person)
    }
}

// What is wrong with the heroes the [entry] of the art index [file] of [owner] shows by its [picture]: each class it
// lists that is no class [loaded], and each species that is no species loaded, since a hero is shown by the picture only
// through the ids of their own class and species.
internal fun heroes(owner: String, file: String, picture: String, entry: Yaml.Mapping, loaded: (ContentId) -> Boolean): List<PackFinding> =
    HEROES.flatMap { (key, kind) ->
        names(entry[key]).filter { shown -> ContentId.parse(shown)?.takeIf { it.kind == kind }?.let(loaded) != true }
            .map { PackFinding.HeroOfNothing(owner, file, picture, it, kind) }
    }

// The face the [entry] of the art index [file] of [owner] gives in its [picture], where its numbers cannot be one.
internal fun face(owner: String, file: String, picture: String, entry: Yaml.Mapping): List<PackFinding> =
    if (entry["face"] != null && faceIn(entry) == null) listOf(PackFinding.NotAFace(owner, file, picture)) else emptyList()

// The ids of the classes and species an entry of an art index shows heroes of.
internal fun heroesShownBy(entry: Yaml.Mapping): List<String> = HEROES.flatMap { (key, _) -> names(entry[key]) }

// Where an entry of an art index lists the heroes it shows, by the kind of content each id there must name.
private val HEROES = listOf("classes" to "class", "species" to "species")

// An adventure's people are story data, not content, so an npc is found among the adventures' npcs.
private const val NPC = "npc"

// Every text under [value] that names a file of the plugin's pictures, whatever the key it is written under.
private fun collect(value: Yaml, into: MutableSet<String>) {
    when (value) {
        is Yaml.Text -> if (value.text.startsWith(ASSETS)) into += value.text
        is Yaml.Mapping -> value.entries.forEach { collect(it.second, into) }
        is Yaml.Sequence -> value.items.forEach { collect(it, into) }
        is Yaml.Number, is Yaml.TrueOrFalse, Yaml.Nothing -> Unit
    }
}

// What is wrong with how a shipped plugin credits the pictures and sounds it holds.
private fun credits(storage: Folders, plugin: Catalog.Plugin, files: Set<String>): List<PackFinding> {
    val id = plugin.manifest.id
    val media = plugin.files.filter { it.startsWith(ASSETS) && it != ART_INDEX && it != CREDITS }
    if (media.isEmpty()) return emptyList()
    val file = "${plugin.root}/$CREDITS"
    val found = mutableListOf<PackFinding>()
    val credited = if (CREDITS !in files) emptySet() else when (val read = Credits.of(yamlAt(storage, file))) {
        is Credits.Malformed -> emptySet<String>().also { found += PackFinding.CreditsMalformed(id, file, read.at, read.problem) }
        is Credits.Read -> read.credits.map { "$ASSETS${it.file}" }.toSet()
    }
    found += media.filter { it !in credited }.map { PackFinding.Uncredited(id, "${plugin.root}/$it") }
    found += credited.filter { it !in files }.map { PackFinding.CreditedNotThere(id, file, it) }
    return found
}
