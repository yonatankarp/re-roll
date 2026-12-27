package com.yonatankarp.reroll.yaml.library

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.Folders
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

private const val MANIFEST_FILE = ".manifest.yaml"
private val LEVEL = pattern("""^level\s*(\d+)\s*:\s*""")
private val TRAILING_GROUP = pattern("""\s*\([^)]*\)\s*$""", ignoreCase = false)
private val NOT_A_WORD = Regex("[^a-z0-9]+")
private val EDGE_DASH = Regex("^-|-$")
private val PLACEHOLDER = Regex("""\{(name|table|path(\d+))}""")

/** What an item of a book's manifest is: linked to an entity, or what a rule says, or read by no rule. */
sealed interface ItemVerdict {
    val item: ManifestItem

    /** Linked to the [entity]. */
    data class Linked(override val item: ManifestItem, val entity: Entity) : ItemVerdict

    /** Part of the book's structure. */
    data class Structural(override val item: ManifestItem) : ItemVerdict

    /** Not played, on purpose. */
    data class NotPlayed(override val item: ManifestItem) : ItemVerdict

    /** Missing the entity of the [kind] a rule says it names. */
    data class Missing(override val item: ManifestItem, val kind: String) : ItemVerdict

    /** Read by no rule. */
    data class Unmapped(override val item: ManifestItem) : ItemVerdict
}

/** Each book's manifest of items read ([books]), and the [issues]: manifests and rules that cannot be read, links to nothing. */
class ManifestReport(books: List<Pair<String, List<ItemVerdict>>>, issues: List<Issue>) {
    val books: List<Pair<String, List<ItemVerdict>>> = books.toList()
    val issues: List<Issue> = issues.toList()

    /** Whether the check fails: an issue, or an item no rule reads or one missing the entity a rule says it names. */
    val fails: Boolean get() = failures > 0

    /** How many things fail the check: each issue, and each item no rule reads or missing the entity a rule says it names. */
    val failures: Int
        get() = issues.size + books.sumOf { (_, verdicts) -> verdicts.count { it is ItemVerdict.Missing || it is ItemVerdict.Unmapped } }

    /** One line per book, then each of its items missing or unmapped, with its table where it names one. */
    fun lines(): List<String> = books.flatMap { (book, verdicts) ->
        val counts = "${verdicts.size} items: ${verdicts.count { it is ItemVerdict.Linked }} linked, " +
            "${verdicts.count { it is ItemVerdict.Structural }} structural, ${verdicts.count { it is ItemVerdict.NotPlayed }} not played, " +
            "${verdicts.count { it is ItemVerdict.Missing }} missing, ${verdicts.count { it is ItemVerdict.Unmapped }} unmapped"
        listOf("Manifest $book: $counts") + verdicts.mapNotNull { verdict ->
            val label = when (verdict) {
                is ItemVerdict.Missing -> "missing ${verdict.kind}"
                is ItemVerdict.Unmapped -> "unmapped"
                is ItemVerdict.Linked, is ItemVerdict.Structural, is ItemVerdict.NotPlayed -> return@mapNotNull null
            }
            val item = verdict.item
            val where = item.path.joinToString(" > ") + (item.table?.takeIf { it.isNotEmpty() }?.let { " [$it]" } ?: "")
            "  $label: ${item.name} (${item.what.written} ${item.id}, in $where)"
        }
    }
}

/** The ids a manifest rule's [template] names for an [item]: with the level its name repeats at first, where it has one. */
fun templateIds(template: String, item: ManifestItem): List<String> {
    val id = PLACEHOLDER.replace(template) { found ->
        idSlug(
            when {
                found.groupValues[1] == "name" -> bare(item.name)
                found.groupValues[1] == "table" -> item.table.orEmpty()
                else -> found.groupValues[2].toIntOrNull()?.let { item.path.getOrNull(it) }.orEmpty()
            },
        )
    }
    // A name the book repeats at a later level, as Improved Brutal Strike, ends in that level.
    val level = LEVEL.find(item.name)?.groupValues?.get(1) ?: return listOf(id)
    return listOf("$id-$level", id)
}

/**
 * What each of a [book]'s [items] is, the book of an [edition] read by its manifest [rules] against the entities
 * [index] holds: an explicit link, else the first rule that applies, else unmapped.
 */
fun classifyItems(book: String, edition: String, items: List<ManifestItem>, rules: ManifestRules, index: EntityIndex): List<ItemVerdict> {
    val links = rules.links.toMap()
    return items.map { item ->
        val named = links[item.id].orEmpty().firstNotNullOfOrNull { index.byId[it] }
        if (named != null) return@map ItemVerdict.Linked(item, named)
        val rule = rules.rules.firstOrNull { it.applies(item) } ?: return@map ItemVerdict.Unmapped(item)
        when (rule.`is`) {
            STRUCTURAL -> return@map ItemVerdict.Structural(item)
            NOT_PLAYED -> return@map ItemVerdict.NotPlayed(item)
        }
        if (rule.id != null) {
            val exact = templateIds(rule.id, item).firstNotNullOfOrNull { index.byId[if (':' in it) it else "$book:${rule.`is`}/$it"] }
            return@map exact?.let { ItemVerdict.Linked(item, it) } ?: ItemVerdict.Missing(item, rule.`is`)
        }
        val hit = index.match(item.name, EntityIndex.Scope(book, edition, rule.match ?: listOf(rule.`is`), asked = true, adventure = null))
        // Only the book's own entity counts, or one of the books the rule names: another's says nothing of this import.
        val counts = hit != null && (hit.ofBook == book || rule.from.orEmpty().any { it == hit.ofBook || it == hit.plugin })
        if (hit != null && counts) ItemVerdict.Linked(item, hit) else ItemVerdict.Missing(item, rule.`is`)
    }
}

/** Each book with a manifest under the [roots] of [storage], its items read against the entities [coverage] found. */
fun checkManifests(storage: Folders, roots: List<String>, coverage: CoverageReport): ManifestReport {
    val editions = coverage.books.associate { it.book to it.edition }
    val index = EntityIndex(coverage.entities + adventureNpcs(storage, roots, editions))
    val issues = mutableListOf<Issue>()
    val books = mutableListOf<Pair<String, List<ItemVerdict>>>()
    for (root in roots) {
        for (book in manifestsIn(storage, root)) {
            val path = "$root/coverage/$book$MANIFEST_FILE"
            // A file that is no YAML document is told, never read as one with no items or no rules (#276).
            val written = documentAt(storage, path)
            if (written is YamlDocument.Unreadable) {
                issues += Issue(book, path, "cannot read: ${written.reason}")
                continue
            }
            val items = when (val read = manifestItemsOf((written as? YamlDocument.Read)?.yaml)) {
                is Decoded.Read -> read.value
                is Decoded.Refused -> null.also { issues += read.flaws.map { Issue(book, path, it.message) } }
            } ?: continue
            val rulesPath = "$root/coverage/$book.yaml"
            val rulesDocument = if (storage.locate(rulesPath).file.isRegularFile()) documentAt(storage, rulesPath) else null
            if (rulesDocument is YamlDocument.Unreadable) {
                issues += Issue(book, rulesPath, "cannot read: ${rulesDocument.reason}")
                continue
            }
            val file = (rulesDocument as? YamlDocument.Read)?.yaml
            val coverageFile = when (val read = if (file == null) null else CoverageFile.of(file)) {
                null -> null
                is Decoded.Read -> read.value
                is Decoded.Refused -> null.also { issues += read.flaws.map { Issue(book, rulesPath, it.message) } }
            }
            if (file != null && coverageFile == null) continue
            val rules = when (val read = ManifestRules.of(coverageFile?.manifest)) {
                is Decoded.Read -> read.value
                is Decoded.Refused -> null.also { issues += read.flaws.map { Issue(book, rulesPath, it.message) } }
            } ?: continue
            val ids = items.map { it.id }.toSet()
            for ((item, entities) in rules.links) {
                if (item !in ids) issues += Issue(book, rulesPath, "manifest links $item, which no item has")
                entities.filter { it !in index.byId }.forEach { issues += Issue(book, rulesPath, "manifest links $item to $it, which no entity has") }
            }
            books += book to classifyItems(book, editions[book].orEmpty(), items, rules, index)
        }
    }
    return ManifestReport(books, issues)
}

// An adventure's people are story data, not content entries, so coverage never sees them; a book's manifest names them
// all the same, as `<adventure>:npc/<id>`, reached by a rule's `from`, of the edition of the first book it plays from.
internal fun adventureNpcs(storage: Folders, roots: List<String>, editions: Map<String, String>): List<Entity> = roots.flatMap { root ->
    val (folder, inside) = storage.locate("$root/adventures")
    if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return@flatMap emptyList()
    folder.listDirectoryEntries().filter { it.resolve("npcs.yaml").isRegularFile() }.sortedBy { "${it.name}/" }.flatMap { adventure ->
        val at = "$root/adventures/${adventure.name}"
        val manifest = yamlAt(storage, "$at/plugin.yaml")?.mapping()
        val plugin = manifest?.get("id")?.text()
        val npcs = yamlAt(storage, "$at/npcs.yaml")?.sequence()
        if (plugin == null || npcs == null) return@flatMap emptyList()
        val edition = manifest["requires"]?.sequence().orEmpty().mapNotNull { editions[it.mapping()?.get("plugin")?.text()] }.firstOrNull().orEmpty()
        npcs.mapNotNull { it.mapping() }.mapNotNull { npc ->
            val id = npc["id"]?.text()
            val name = npc["name"]?.text()
            if (id == null || name == null) null else Entity(id = "$plugin:npc/$id", plugin = plugin, kind = "npc", name = name, edition = edition)
        }
    }
}

// The books with a manifest in the [root]'s coverage folder, in code-point order.
private fun manifestsIn(storage: Folders, root: String): List<String> {
    val (folder, inside) = storage.locate("$root/coverage")
    if (!folder.isDirectory() || !folder.toRealPath().startsWith(inside.toRealPath())) return emptyList()
    return folder.listDirectoryEntries().filter { it.isRegularFile() && it.name.endsWith(MANIFEST_FILE) }.map { it.name.removeSuffix(MANIFEST_FILE) }.sorted()
}

// Whether the rule applies to the item: what it is, its level, the headings above it, its table and its name.
private fun ManifestRules.Rule.applies(item: ManifestItem): Boolean =
    (what == null || item.what in what) &&
        (levels == null || (item.level != null && item.level in levels)) &&
        (path?.containsMatchIn(item.path.joinToString(" > ")) ?: true) &&
        (table?.containsMatchIn(item.table.orEmpty()) ?: true) &&
        (name?.containsMatchIn(item.name) ?: true)

// The item's name without a level label or a trailing group.
private fun bare(name: String): String = name.replaceFirst(LEVEL, "").replaceFirst(TRAILING_GROUP, "")

// As the importer names ids: an apostrophe is a word break ("thief-s-reflexes").
private fun idSlug(text: String): String = text.lowercase().replace(NOT_A_WORD, "-").replace(EDGE_DASH, "")
