package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_KINDS
import com.yonatankarp.reroll.dnd.yaml.GLOSSARY_TERMS
import com.yonatankarp.reroll.importer.draft.writeWhole
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.rulings.RulesTerms
import com.yonatankarp.reroll.importer.rulings.Ruling
import com.yonatankarp.reroll.importer.rulings.TopHeading
import com.yonatankarp.reroll.importer.rulings.rulingIndex
import com.yonatankarp.reroll.importer.rulings.rulingsJson
import com.yonatankarp.reroll.importer.rulings.subjectsOf
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.world.WorldDraft
import com.yonatankarp.reroll.importer.world.draftWorld
import com.yonatankarp.reroll.importer.world.isLore
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.importer.yaml.yamlText
import com.yonatankarp.reroll.installed.dndCoverage
import com.yonatankarp.reroll.yaml.library.EntityIndex
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.ShelvedPlugin
import com.yonatankarp.reroll.yaml.library.Verdict
import com.yonatankarp.reroll.yaml.library.checkCoverage
import com.yonatankarp.reroll.yaml.library.shelf
import com.yonatankarp.reroll.yaml.library.singular
import com.yonatankarp.reroll.yaml.library.slug
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.io.File

// An erratum's top heading names the book it corrects. These name a book the library holds by another title.
private val ALIASES = mapOf("5e player's handbook" to "basic-rules-2014")

// The 2014 books print a condition or a sense in lower case, unlike an action or a skill ("help", "history").
private val LOWER_CASE = setOf("condition", "sense")

// Rules terms a book names in one lower-case word that is rarely anything else.
private val TERM_WORDS = setOf("concentration", "surprise", "cantrip")

private val QUOTES = JsRegex("[’‘]", "g")
private val SAGE_ADVICE = JsRegex("sage advice", "i")
private val IN_LAIR = JsRegex("""\bin Lair\b""")

private fun plain(title: String) = QUOTES.replace(title, "'").lowercase()
private fun pluginOf(id: String) = id.substring(0, id.indexOf(':').coerceAtLeast(0))
private fun nameKey(edition: String, name: String) = "$edition|${singular(slug(name))}"

// The kind an id names between its plugin and the slash before its name.
private fun idKind(id: String): String = id.substringAfter(':').substringBefore('/')

// A class or subclass of the SRD's as its owners are read: its id, a subclass's class, and what each level grants.
private fun grantingOf(item: Value): Granting? {
    val entry = item as? Value.Mapping ?: return null
    val id = (entry["id"] as? Value.Text)?.text ?: return null
    val levels = (entry["levels"] as? Value.Sequence)?.items.orEmpty().map { level ->
        ((level as? Value.Mapping)?.get("grants") as? Value.Sequence)?.items.orEmpty().mapNotNull { (it as? Value.Text)?.text }
    }
    return Granting(id, (entry["class"] as? Value.Text)?.text, levels)
}

/** A book's drafts and its families' and lairs' links, from where the book nests them. */
private class Plan(
    val book: String,
    val edition: String,
    val verdicts: List<Verdict>,
    val record: ShelvedPlugin?,
    val world: String,
    val drafts: List<WorldDraft>,
    val homeless: List<String>,
    val placed: List<Placed>,
    val links: LinkedHashMap<String, List<String>>,
    val visible: (String) -> Boolean,
)

/**
 * The world step over the plugins and the [books] beside them: an entity written for every library heading coverage
 * says should be one of lore, a ruling, D&D's rules glossary, a monster family or lair, or the environment's, downtime's
 * and options' text kinds, in the book's rules plugin (lore in its world plugin, made where it has none); each ruling
 * book's index of the sections its rulings rule on; each book's indexes of the sections its families and lairs link and
 * of its sections' text kinds; and the skills a book's table of skills lists. Each problem is told to [warn]; the line
 * telling what was written is returned. One run leaves what running it again over its output would: where it writes
 * entries, which change the coverage its indexes are read from, it passes again to write the indexes from them.
 */
fun writeWorld(books: File, warn: (String) -> Unit): String {
    val warnings = mutableListOf<String>()
    val first = worldPass(books, warnings::add)
    // The second pass's warnings are the ones a later run tells, of what is left.
    if (first.wrote > 0) {
        warnings.clear()
        val second = worldPass(books, warnings::add)
        if (second.wrote > 0) warnings += "${second.wrote} entries more on a second pass: the world step does not settle"
    }
    warnings.forEach(warn)
    return first.line
}

// What one pass wrote: the line telling it, and how many entries.
private class Pass(val line: String, val wrote: Int)

private fun worldPass(books: File, warn: (String) -> Unit): Pass {
    val base = books.absoluteFile.parentFile
    val roots = listOf("plugins", books.name)
    fun read(path: String): String? = File(base, path).takeIf { it.isFile }?.readText()
    fun write(path: String, text: String) = writeWhole(File(base, path), text)

    val storage = Folders(base.toPath())
    // Only the plugins the game reads: one whose manifest it refuses is no plugin here either.
    val readable = scanPlugins(storage, roots).installed.map { it.id.value }.toSet()
    val catalog = shelf(storage, roots).filter { it.id in readable }.associateBy { it.id }
    val report = checkCoverage(storage, roots, dndCoverage)
    val index = EntityIndex(report.entities)
    // The terms the game explains stay terms in every edition, so a 2014 ruling's "Resistance" isn't the cantrip.
    // Not a weapon's mastery or property, which 2014 books don't have and whose names are spells' too (Slow).
    val terms = GLOSSARY_TERMS.filter { !it.entity.startsWith("weapon-") }.flatMap { term ->
        report.entities.filter { it.id.endsWith(":${term.entity}") }.map { singular(slug(it.name)) }
    }.toSet()
    val editions = report.entities.associate { it.plugin to it.edition }

    // A book's title as its index writes it, the book's id where it writes none; a title that is no text is written
    // as it stands and names no book an erratum corrects.
    val titles = linkedMapOf<String, Value>()
    val rootOf = mutableMapOf<String, String>()
    for (book in report.books.map { it.book }) {
        for (root in roots) {
            val text = read("$root/library/$book/index.json") ?: continue
            titles[book] = (readJsonValue(text) as? Value.Mapping)?.get("title")?.takeIf { it != Value.Null } ?: Value.Text(book)
            rootOf[book] = root
            break
        }
    }
    val byTitle = mutableMapOf<String, TopHeading.Book>()
    fun ref(plugin: String) = editions[plugin]?.let { TopHeading.Book(plugin, it) }
    for ((book, title) in titles) if (title is Value.Text) ref(book)?.let { byTitle[plain(title.text)] = it }
    for ((title, plugin) in ALIASES) ref(plugin)?.let { byTitle[title] = it }
    // A Sage Advice heading is the compendium's own; any other top heading is a book its errata correct.
    fun bookOf(title: String): TopHeading =
        if (SAGE_ADVICE.test(title)) TopHeading.NotABook else byTitle[plain(title)] ?: TopHeading.Unheld

    // A 2024 stat block that prints in-Lair numbers is one of its lair's owners.
    val inLair = report.entities.filter { it.kind == "monster" }.associate { entity ->
        val text = catalog[entity.plugin]?.let { read("${it.root}/monsters/${entity.id.substringAfter('/')}.yaml") }
        entity.id to IN_LAIR.test(text.orEmpty())
    }

    // The core books' entries each SRD entry copies, which its sections describe too (families, rulings).
    fun srdEntries(folder: String): List<Granting> {
        val record = catalog[SRD] ?: return emptyList()
        return record.files.filter { it.startsWith("$folder/") }.flatMap { name ->
            val written = readYamlValue(read("${record.root}/$name").orEmpty())
            ((written as? Value.Sequence)?.items ?: listOf(written)).mapNotNull(::grantingOf)
        }
    }
    val originals = srdOriginals(report.entities.map { it.id }, srdOwners(srdEntries("classes"), srdEntries("subclasses")))

    // A book's lore goes in the world plugin its rules plugin requires, or in a new one named for the book.
    fun worldOf(book: String, record: ShelvedPlugin?): String =
        record?.requires?.firstOrNull { catalog[it]?.kind == "world" } ?: "$book-world"
    fun worldRoot(record: ShelvedPlugin, world: String): String =
        catalog[world]?.root ?: "${record.root.substring(0, record.root.lastIndexOf("/rules/"))}/worlds/$world"

    val plans = report.books.map { coverage ->
        val book = coverage.book
        val edition = coverage.edition
        val record = catalog[book]
        val world = worldOf(book, record)
        // A heading linked to another edition's entity is its reprint's reference text, not lore of its own.
        val shown = coverage.verdicts.map { verdict ->
            if (verdict !is Verdict.Linked) return@map verdict
            val told = verdict.entities.map { if (index.byId[it.id]?.edition != edition) it.copy(kind = "reprint") else it }
            Verdict.Linked(verdict.heading, told.first(), told.drop(1))
        }
        val taken = record?.files.orEmpty().toSet() + catalog[world]?.files.orEmpty()
        val (drafts, homeless) = draftWorld(book, titles[book] ?: Value.Text(book), shown, taken, WORLD_TEXT_KINDS, world)
        val drafted = drafts.associate { it.entry.library.firstOrNull() to it.entry.id }
        val placed = coverage.verdicts.map { verdict ->
            val heading = verdict.heading
            val linked = (verdict as? Verdict.Linked)?.entities.orEmpty().map { it.id }
            // An entry drafted stands for the one the heading was told as, never for those linked beside it.
            Placed(heading.file, heading.level, heading.text, heading.body, drafted[heading.id]?.let { listOf(it) + linked.drop(1) } ?: linked)
        }
        val seen = setOf(book) + record?.requires.orEmpty()
        val visible = { id: String -> pluginOf(id) in seen }
        val links = familyLinks(
            book,
            placed,
            Look(
                inLair = { inLair[it] ?: false },
                named = { name ->
                    index.match(name, EntityIndex.Scope(book, edition, listOf("monster"), asked = true, adventure = null))?.id?.takeIf(visible)
                },
                people = report.entities.filter { it.ofBook == book && (it.kind == "monster" || it.kind == "npc") }.map { it.id to it.name },
            ),
        )
        // Where a family's section names its stat blocks only in prose or in another book, the coverage file does.
        for ((id, ids) in coverage.members) links[id] = ids
        Plan(book, edition, coverage.verdicts, record, world, drafts, homeless, placed, links, visible)
    }
    // A family heading holding its own book's stat blocks owns its name in its edition, as do families written before.
    val owned = mutableMapOf<String, String>()
    for (entity in report.entities.filter { it.kind == "monster-family" }) owned[nameKey(entity.edition, entity.name)] = entity.id
    for (plan in plans) {
        for ((_, entry) in plan.drafts) {
            if (plan.links[entry.id].orEmpty().any { it.startsWith("${plan.book}:") }) owned[nameKey(plan.edition, entry.name)] = entry.id
        }
    }

    // Each stat block's families in its own book, for a book that prints it too, as the Basic Rules.
    val familiesOf = mutableMapOf<String, List<String>>()
    for (plan in plans) {
        for ((family, ids) in plan.links) {
            for (id in ids) if (":monster-family/" in family && pluginOf(id) == pluginOf(family)) familiesOf[id] = familiesOf[id].orEmpty() + family
        }
    }
    // The heading each entity's own book describes it under, as coverage links it: one told as it before one that
    // states it beside another entity, which may come earlier in the book.
    val sectionOf = mutableMapOf<String, Heading>()
    for (coverage in report.books) {
        val linked = coverage.verdicts.filterIsInstance<Verdict.Linked>()
        for ((entity, heading) in linked.map { it.entity to it.heading } + linked.flatMap { verdict -> verdict.others.map { it to verdict.heading } }) {
            if (entity.ofBook == heading.book) sectionOf.putIfAbsent(entity.id, heading)
        }
    }
    val counts = linkedMapOf<String, Int>()
    fun counted(kind: String) {
        counts[kind] = (counts[kind] ?: 0) + 1
    }
    val rulings = report.entities.filter { it.kind == "ruling" }.map { Ruling(it.plugin, it.library, it.about) }.toMutableList()
    val glossary = RulesTerms(terms, GLOSSARY_KINDS.values.toSet(), LOWER_CASE, TERM_WORDS)
    for (plan in plans) {
        val book = plan.book
        val links = plan.links
        val library = "${rootOf[book] ?: books.name}/library/$book"
        plan.homeless.forEach { warn("$it: a keyed area with no place") }
        val record = plan.record
        if (record?.kind != "rules") {
            if (plan.drafts.isNotEmpty()) warn("$book: no rules plugin for its ${plan.drafts.size} entities")
            continue
        }
        val at = plan.verdicts.withIndex().associate { (i, verdict) -> verdict.heading.id to i }

        // A family listing only other books' stat blocks under another book's family's name is that family, linked on
        // the next run. A family listing it lists that family instead.
        val skipped = mutableMapOf<String, String>()
        for ((_, entry) in plan.drafts) {
            val other = owned[nameKey(plan.edition, entry.name)]
            if (":monster-family/" in entry.id && other != null && other != entry.id && links[entry.id].orEmpty().none { it.startsWith("$book:") }) {
                skipped[entry.id] = other
            }
        }
        skipped.keys.forEach(links::remove)
        for (entry in links.entries) entry.setValue(entry.value.map { skipped[it] ?: it }.filter(plan.visible).distinct())
        val indexed = LinkedHashMap(links)
        for (entity in plan.placed.flatMap { it.entities }.filter { pluginOf(it) != book }) {
            for (family in (listOf(entity) + originals(entity)).flatMap { familiesOf[it].orEmpty() }) {
                indexed[family] = (indexed[family].orEmpty() + entity).distinct()
            }
        }
        val related = linksIndex(
            plan.placed.map { Placed(it.file, it.level, it.text, it.body, it.entities.filter { id -> id !in skipped }) },
            indexed,
        ) { id -> sectionOf[id]?.takeIf { it.book != book }?.let { Elsewhere(it.book, it.file, it.text) } }
        if (related.isNotEmpty()) write("$library/links.json", linksJson(related))
        for ((id, ids) in links) if (ids.isEmpty()) warn("$id: no stat blocks found")

        // The sections that are an environment, downtime or character option entity, and which.
        val kinds = linkedMapOf<String, MutableList<ShownSection>>()
        for (heading in plan.placed) {
            for (kind in heading.entities.map(::idKind).distinct().filter { it in SHOWN_KINDS }) {
                kinds.getOrPut(heading.file) { mutableListOf() } += ShownSection(heading.text, kind)
            }
        }
        if (kinds.isNotEmpty()) write("$library/kinds.json", kindsJson(kinds))

        val worldRoot = worldRoot(record, plan.world)
        if (plan.world !in catalog && plan.drafts.any { isLore(it.file.substringBefore('/')) }) {
            val text = read("${record.root}/plugin.yaml").orEmpty()
            write("$worldRoot/plugin.yaml", worldManifest(plan.world, manifestOf(text)["distribution"]))
            write("${record.root}/plugin.yaml", requiringWorld(text, plan.world))
        }
        for ((file, entry) in plan.drafts) {
            if (entry.id in skipped) continue
            val kind = file.substringBefore('/')
            val more = when (kind) {
                "monster-families" -> listOf("members" to Value.Sequence(links[entry.id].orEmpty().map(Value::Text)))
                "lairs" -> listOf("owners" to Value.Sequence(links[entry.id].orEmpty().map(Value::Text)))
                "rulings" -> {
                    val about = subjectsOf(plan.verdicts, at[entry.library.firstOrNull()] ?: -1, plan.edition, index, ::bookOf, glossary)
                    rulings += Ruling(book, entry.library, about)
                    if (about.isEmpty()) emptyList() else listOf("about" to Value.Sequence(about.map(Value::Text)))
                }
                else -> emptyList()
            }
            write("${if (isLore(kind)) worldRoot else record.root}/$file", yamlText(Value.Sequence(listOf(entry.value(more))), 0))
            counted(kind)
        }

        // The skills a 2024 book lists in its Skills table, each linked to the heading nearest it: the last in reading
        // order whose text holds the whole table, not an ability's few.
        var table: Pair<String, List<SkillRow>>? = null
        for (verdict in plan.verdicts) {
            val rows = skillRows(verdict.heading.body)
            if (rows.isNotEmpty() && rows.size >= (table?.second?.size ?: 0)) table = verdict.heading.id to rows
        }
        for (row in table?.second.orEmpty()) {
            val file = "skills/${row.id}.yaml"
            if (file in record.files) continue
            val entry = Value.Mapping(
                listOf(
                    "id" to Value.Text("$book:skill/${row.id}"),
                    "name" to Value.Text(row.name),
                    "source" to (titles[book] ?: Value.Text(book)),
                    "text" to Value.Text(row.text),
                    "library" to Value.Sequence(listOfNotNull(table?.first).map(Value::Text)),
                ),
            )
            write("${record.root}/$file", yamlText(Value.Sequence(listOf(entry)), 0))
            counted("skills")
        }
    }
    for ((book, sections) in rulingIndex(rulings, report.books.flatMap { it.verdicts }, originals)) {
        write("${rootOf[book] ?: books.name}/library/$book/rulings.json", rulingsJson(sections))
    }
    return Pass("Wrote ${counts.entries.joinToString(", ") { "${it.key} ${it.value}" }.ifEmpty { "nothing" }}", counts.values.sum())
}
