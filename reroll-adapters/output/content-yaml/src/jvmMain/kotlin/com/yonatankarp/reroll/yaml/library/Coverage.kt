package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.documentAt
import com.yonatankarp.reroll.yaml.plugin.mapping
import com.yonatankarp.reroll.yaml.plugin.sequence
import com.yonatankarp.reroll.yaml.plugin.text
import com.yonatankarp.reroll.yaml.plugin.yamlAt
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name
import kotlin.io.path.readText

private val ENTRY_FILE = Regex("""^[^/]+/[^/]+\.yaml$""")
private val KIND_OF_ID = Regex("""^[^:]+:([^/]+)/""")

/**
 * What coverage needs of the rule system the books play: its [id], the edition a plugin of it plays, from the edition
 * its manifest writes or null ([edition]), the kinds of its [lore], whose names are common words and are linked only
 * where a rule asks, and, by kind, the values it plays that must each name an entity once the books hold any of the
 * kind ([played]).
 */
class CoverageSystem(
    val id: String,
    val edition: (String?) -> String,
    lore: Set<String>,
    played: List<Pair<String, List<String>>>,
) {
    val lore: Set<String> = lore.toSet()
    val played: List<Pair<String, List<String>>> = played.toList()
}

/**
 * Every book's library under the roots, each heading classified: the [books], every entity the plugins hold
 * ([entities]), and the [issues], coverage files that cannot be read and links to nothing.
 */
class CoverageReport(books: List<Book>, entities: List<Entity>, issues: List<Issue>) {
    val books: List<Book> = books.toList()
    val entities: List<Entity> = entities.toList()
    val issues: List<Issue> = issues.toList()

    /**
     * A [book] of an [edition], what each of its headings is ([verdicts]), and the stat blocks its coverage file gives
     * each monster family its section names only in prose or in another book ([members]), as written.
     */
    class Book(val book: String, val edition: String, verdicts: List<Verdict>, members: List<Pair<String, List<String>>> = emptyList()) {
        val verdicts: List<Verdict> = verdicts.toList()
        val members: List<Pair<String, List<String>>> = members.toList()
    }

    /** How many things fail the check: each issue, and each heading missing its entity. */
    val failures: Int get() = issues.size + books.sumOf { book -> book.verdicts.count { it is Verdict.Missing } }

    /** Whether the check fails: an issue, or a heading missing its entity. */
    val fails: Boolean get() = failures > 0

    /** One line for all the books, one per book, then the missing headings by the kind of entity each should have. */
    fun lines(): List<String> {
        val all = books.flatMap { it.verdicts }
        val byId = entities.associateBy { it.id }

        // Linked to an entity of another edition, or to an older one reprinted there: reference text, not played.
        fun reprinted(verdicts: List<Verdict>, edition: String): String {
            val n = verdicts.filterIsInstance<Verdict.Linked>().count { verdict ->
                verdict.entities.mapNotNull { byId[it.id] }.any { it.edition != edition || it.reprint != null }
            }
            return if (n > 0) " ($n to a reprint)" else ""
        }
        fun sums(verdicts: List<Verdict>, edition: String?): String =
            "${verdicts.size} headings: ${verdicts.count { it is Verdict.Linked }} linked" +
                (edition?.let { reprinted(verdicts, it) } ?: "") +
                ", ${verdicts.count { it is Verdict.Structural }} structural, ${verdicts.count { it is Verdict.Missing }} missing"
        return listOf("Library coverage, ${books.size} books, ${sums(all, null)}") +
            books.map { book ->
                val missing = missingByKind(book.verdicts)
                "  ${book.book}: ${sums(book.verdicts, book.edition)}${if (missing.isNotEmpty()) " ($missing)" else ""}"
            } +
            (if (all.isNotEmpty()) listOf("Missing by kind: ${missingByKind(all).ifEmpty { "none" }}") else emptyList())
    }

    // The missing headings counted by kind, most first, then by kind.
    private fun missingByKind(verdicts: List<Verdict>): String =
        verdicts.filterIsInstance<Verdict.Missing>().groupingBy { it.kind }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .joinToString(", ") { "${it.key} ${it.value}" }
}

/**
 * Reads every book's library under the [roots] of [storage], with its rules in `coverage/<book>.yaml`, and every
 * entity of the plugins there, world plugins' among them, each played by [system], and classifies each heading. A book
 * whose library holds its record of section ids ([SectionIds]) has each id an entity or its coverage file names read
 * through the record's aliases, and the record checked against its headings.
 */
fun checkCoverage(storage: Folders, roots: List<String>, system: CoverageSystem): CoverageReport {
    val plugins = shelf(storage, roots)
    val byId = plugins.associateBy { it.id }
    val issues = mutableListOf<Issue>()
    fun editionOf(plugin: String): String? {
        val shelved = byId[plugin] ?: return null
        return when {
            shelved.kind == "world" -> shelved.edition ?: ""
            shelved.system == system.id -> system.edition(shelved.edition)
            else -> shelved.edition ?: ""
        }
    }
    // Each world plugin's book: the rules plugin that requires it, whose library its lore comes from.
    val owners = mutableMapOf<String, String>()
    for (plugin in plugins.sortedBy { it.id }) {
        if (plugin.kind != "rules") continue
        for (needed in plugin.requires) if (byId[needed]?.kind == "world") owners.putIfAbsent(needed, plugin.id)
    }
    val entities = plugins.flatMap { plugin -> entitiesOf(storage, plugin, owners[plugin.id], editionOf(owners[plugin.id] ?: plugin.id) ?: "", system.lore) }
    // Each value the rule system plays names an entity, once the books hold any of its kind.
    for ((kind, keys) in system.played) {
        val names = entities.filter { it.kind == kind }.map { it.id.substringAfter('/') }.toSet()
        if (names.isEmpty()) continue
        keys.filter { it !in names }.forEach { issues += Issue(system.id, null, "$kind \"$it\", which the system plays, has no entity in any book") }
    }
    val index = EntityIndex(entities)
    // Each book's record of its section ids, through whose aliases an id an earlier save had still leads to its heading.
    val records = sectionRecords(storage, roots) { book, path -> issues += Issue(book, path, "${SectionIds.FILE} is no record of section ids") }
    val sections = BookSections { records }

    // A link's box fragment names boxes, not a heading, so it is matched by the heading before it.
    // shortcut: a rules entity's box numbers are not counted here (scene, NPC and encounter links' are, by the pack
    // check's linksToNoSection); count them here once a rules entity's link opens its boxes.
    fun resolved(id: String): String = boxesApart(id).first.let { sections.resolve(it) ?: it }
    // Every entity naming each heading, the last read first: it is the one the heading is told as.
    val linkedBy = mutableMapOf<String, ArrayDeque<String>>()
    for (entity in entities) for (id in entity.library) linkedBy.getOrPut(resolved(id)) { ArrayDeque() }.addFirst(entity.id)

    val books = mutableListOf<CoverageReport.Book>()
    val known = mutableSetOf<String>()
    for (root in roots) {
        val library = libraryOf(storage, root)
        // A coverage file with no library to read it against is told, never skipped as a book with nothing to check (#276).
        val shelved = library.map { it.first }.toSet()
        for (book in coveredIn(storage, root).filter { it !in shelved }) {
            issues += Issue(book, "$root/coverage/$book.yaml", "no library: $root/library/$book holds no Markdown file")
        }
        for ((book, names) in library) {
            val path = "$root/coverage/$book.yaml"
            // A file that is no YAML document is told, never read as one with no rules (#276).
            val coverage = when (val document = coverageFileAt(storage, path)) {
                null -> null
                is YamlDocument.Unreadable -> null.also { issues += Issue(book, path, "cannot read: ${document.reason}") }
                is YamlDocument.Read -> when (val read = CoverageFile.of(document.yaml)) {
                    is Decoded.Read -> read.value.let { file ->
                        CoverageFile(file.edition, file.adventure, file.rules, file.links.map { (heading, ids) -> resolved(heading) to ids }, file.members, file.manifest)
                    }
                    is Decoded.Refused -> null.also { issues += read.flaws.map { Issue(book, path, it.message) } }
                }
            }
            val headings = names.flatMap { name -> headingsOf(book, name, textAt(storage, "$root/library/$book/$name")) }
            known += headings.map { it.id }
            records[book]?.let { record -> issues += movedWithoutAlias(book, "$root/library/$book/${SectionIds.FILE}", record, headings) }
            val edition = coverage?.edition ?: editionOf(book) ?: ""
            books += CoverageReport.Book(book, edition, classifyBook(book, edition, coverage, headings, index, linkedBy), coverage?.members.orEmpty())
            for ((family, ids) in coverage?.members.orEmpty()) {
                (listOf(family) + ids).filter { it !in index.byId }
                    .forEach { issues += Issue(book, path, "members of $family name $it, which no entity has") }
            }
            for ((heading, ids) in coverage?.links.orEmpty()) {
                if (heading !in known) issues += Issue(book, path, "links $heading, which no heading has")
                ids.filter { it !in index.byId }.forEach { issues += Issue(book, path, "links $heading to $it, which no entity has") }
            }
        }
    }
    for (entity in entities) issues += linksOf(entity, index, known, ::resolved)
    return CoverageReport(books, entities, issues)
}

// What the [book]'s library no longer matches of its [record] at [path]: a heading the record lacks, a recorded id no
// heading has and no alias leads from, and an alias leading to no heading.
private fun movedWithoutAlias(book: String, path: String, record: SectionIds, headings: List<Heading>): List<Issue> {
    val now = headings.map { it.id.substringAfter('/') }
    val present = now.toSet()
    val recorded = record.ids.toSet()
    val aliased = SectionIds(now, record.aliases)
    return now.filter { it !in recorded }.map { Issue(book, path, "heading $book/$it is not in the record of section ids") } +
        record.ids.filter { aliased.resolve(it) == null }.map { Issue(book, path, "section $book/$it moved with no alias") } +
        record.aliases.filterValues { it !in present }.map { (from, to) -> Issue(book, path, "alias $book/$from leads to $book/$to, which no heading has") }
}

// What the entity names that is not there: library headings no book has, entities it rules on or sees that none is,
// and a reprint that is no entity of its kind, or of a whole id, in another edition.
private fun linksOf(entity: Entity, index: EntityIndex, known: Set<String>, resolved: (String) -> String): List<Issue> {
    val found = mutableListOf<Issue>()
    fun tell(message: String) {
        found += Issue(entity.plugin, null, message)
    }
    entity.library.filter { resolved(it) !in known }.forEach { tell("${entity.id} names library heading $it, which no book has") }
    entity.about.filter { it !in index.byId }.forEach { tell("${entity.id} rules on $it, which no entity has") }
    entity.see?.takeIf { it !in index.byId }?.let { tell("${entity.id} sees $it, which no entity has") }
    entity.reprint?.let { id ->
        val reprint = index.byId[id]
        // Another kind only by its whole id: a 2014 fighting style reprinted as a 2024 feat, Divine Smite as a spell.
        val kindFits = reprint?.kind == entity.kind || ContentId.parse(id) != null
        if (reprint == null || !kindFits || reprint.edition == entity.edition) tell("${entity.id}'s reprint $id is no ${entity.kind} of another edition")
    }
    return found
}

// The story files of an adventure whose items may name library headings for the DM, each with the kind its items are
// told as: they write a slug of the adventure's own, not a content id.
private val STORY_KINDS = mapOf("scenes.yaml" to "scene", "encounters.yaml" to "encounter", "npcs.yaml" to "npc")

// Every entry of the [plugin]'s files of entries, as an entity of the [book] that owns a world plugin, or its own;
// an adventure's only where it names its library headings, its scenes, encounters and NPCs among them, each as
// `<adventure>:<kind>/<slug>`.
private fun entitiesOf(storage: Folders, plugin: ShelvedPlugin, book: String?, edition: String, lore: Set<String>): List<Entity> {
    val linkOnly = plugin.kind == "adventure"
    return plugin.files.filter { ENTRY_FILE.matches(it) || (linkOnly && it in STORY_KINDS) }.flatMap { file ->
        val written = yamlAt(storage, "${plugin.root}/$file") ?: Yaml.Nothing
        (written.sequence() ?: listOf(written)).mapNotNull { item ->
            val entry = item.mapping() ?: return@mapNotNull null
            val slug = entry["id"]?.text() ?: return@mapNotNull null
            val id = STORY_KINDS[file]?.let { "${plugin.id}:$it/$slug" } ?: slug
            val library = entry["library"]?.sequence()
            if (linkOnly && library == null) return@mapNotNull null
            val kind = KIND_OF_ID.find(id)?.groupValues?.get(1).orEmpty()
            Entity(
                id = id,
                plugin = plugin.id,
                book = book,
                kind = kind,
                name = entry["name"]?.text().orEmpty(),
                edition = edition,
                library = library.orEmpty().mapNotNull { it.text() },
                about = entry["about"]?.sequence().orEmpty().mapNotNull { it.text() },
                see = entry["see"]?.text(),
                lore = kind in lore,
                reprint = entry["reprint"]?.text(),
                linkOnly = linkOnly,
            )
        }
    }
}

// Each book's library under the [root], by name, with the names of its Markdown files, each in code-point order.
internal fun libraryOf(storage: Folders, root: String): List<Pair<String, List<String>>> {
    val (folder, inside) = storage.locate("$root/library")
    if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return emptyList()
    return folder.listDirectoryEntries().filter { it.isDirectory() }.map { book ->
        book.name to book.listDirectoryEntries("*.md").filter { it.isRegularFile() }.map { it.name }.sorted()
    }.filter { it.second.isNotEmpty() }.sortedBy { it.first }
}

// The books with a coverage file in the [root]'s coverage folder, a manifest not one of them.
private fun coveredIn(storage: Folders, root: String): List<String> {
    val (folder, inside) = storage.locate("$root/coverage")
    if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return emptyList()
    return folder.listDirectoryEntries("*.yaml").filter { it.isRegularFile() && !it.name.endsWith(".manifest.yaml") }.map { it.name.removeSuffix(".yaml") }.sorted()
}

// The coverage file at [path] as written, or null when there is none.
private fun coverageFileAt(storage: Folders, path: String): YamlDocument? =
    if (storage.locate(path).file.isRegularFile()) documentAt(storage, path) else null

internal fun textAt(storage: Folders, path: String): String = storage.locate(path).file.readText()
