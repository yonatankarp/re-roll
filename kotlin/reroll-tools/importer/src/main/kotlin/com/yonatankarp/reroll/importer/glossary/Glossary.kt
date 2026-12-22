package com.yonatankarp.reroll.importer.glossary

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.page.JsRegex
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File

/**
 * A book's entity that may explain a rules term: its [id] (`<plugin>:<kind>/<name>`), its [file] inside its plugin
 * (`conditions/prone.yaml`), and the library headings it describes (`<book>/<section>#<anchor>`).
 */
data class GlossaryEntity(val id: String, val file: String, val library: List<String>)

/** A rules term: its [id], the [entity] that explains it without its book (`condition/prone`), and the [books] to look in for it alone. */
data class GlossaryTerm(val id: String, val entity: String, val books: List<String>? = null)

/** Where a term is explained: the [book], its library section's [file], and the [entity]'s file in the book's rules plugin. */
data class GlossaryAt(val book: String, val file: String, val entity: String)

/** The glossary index of a [system]: each term explained, by its id in the order the file lists them, and the term ids no book explains ([missing]). */
data class Glossary(val system: String, val terms: Map<String, GlossaryAt>, val missing: List<String>)

// The section a library heading is in: what follows the book, up to its anchor.
private val section = JsRegex("""^[^/]+\/([^#]+)""")

/**
 * Each term of a [system] explained by the first book, of the term's own or else of [books] (best first), that has the
 * term's entity with a library heading: that entity's first heading must name a section, or the term is missing.
 */
fun buildGlossary(system: String, terms: List<GlossaryTerm>, books: List<String>, entities: List<GlossaryEntity>): Glossary {
    val byId = entities.associateBy { it.id }
    val found = LinkedHashMap<String, GlossaryAt>()
    val missing = mutableListOf<String>()
    for (term in terms) {
        val hit = (term.books ?: books).firstNotNullOfOrNull { book ->
            byId["$book:${term.entity}"]?.takeIf { it.library.isNotEmpty() }?.let { book to it }
        }
        val name = hit?.second?.library?.first()?.let { section.find(it)?.groups?.get(1) }
        if (hit != null && name != null) found[term.id] = GlossaryAt(hit.first, "$name.md", hit.second.file)
        else missing += term.id
    }
    // In a JavaScript object's order, as the file lists them: ids that are array indexes first.
    val order = Value.Mapping(found.keys.map { it to Value.Null }).entries.map { it.first }
    return Glossary(system, order.associateWith { found.getValue(it) }, missing)
}

/**
 * The entities of each of [books]' rules plugins under [rules] in the [folders] named, from each folder's `.yaml` files
 * in name order, an entry or a list of them: an entry with a text id, its library headings the texts it lists.
 */
fun glossaryEntities(rules: File, books: Collection<String>, folders: Collection<String>): List<GlossaryEntity> =
    books.flatMap { book ->
        folders.flatMap { folder ->
            val names = rules.resolve(book).resolve(folder).list()?.filter { it.endsWith(".yaml") }?.sorted().orEmpty()
            names.flatMap { name ->
                val read = readYamlValue(rules.resolve(book).resolve(folder).resolve(name).readText())
                val items = (read as? Value.Sequence)?.items ?: listOf(read)
                items.mapNotNull { item ->
                    val entry = item as? Value.Mapping
                    val id = (entry?.get("id") as? Value.Text)?.text ?: return@mapNotNull null
                    val library = (entry["library"] as? Value.Sequence)?.items.orEmpty().filterIsInstance<Value.Text>().map { it.text }
                    GlossaryEntity(id, "$folder/$name", library)
                }
            }
        }
    }

/** [glossary] as its JSON file holds it. */
fun glossaryJson(glossary: Glossary): String = jsonText(
    Value.Mapping(
        listOf(
            "system" to Value.Text(glossary.system),
            "terms" to Value.Mapping(
                glossary.terms.map { (id, at) ->
                    id to Value.Mapping(listOf("book" to Value.Text(at.book), "file" to Value.Text(at.file), "entity" to Value.Text(at.entity)))
                },
            ),
            "missing" to Value.Sequence(glossary.missing.map(Value::Text)),
        ),
    ),
) + "\n"

/** What building [glossary] tells: how many terms, from which books, and the terms none explains (`-` for none). */
fun glossarySummary(glossary: Glossary): String =
    "glossary: ${glossary.terms.size} terms from ${glossary.terms.values.map { it.book }.distinct().joinToString(", ")}; " +
        "none for ${glossary.missing.joinToString(", ").ifEmpty { "-" }}"

/**
 * Builds the glossary of a [system] from the rules plugins under [booksRoot]`/rules` of [books] and of the books a term
 * names for itself, reading the [folders] named, writes it to `library/glossary.json` there, and gives its summary.
 */
fun writeGlossary(booksRoot: File, system: String, terms: List<GlossaryTerm>, books: List<String>, folders: Collection<String>): String {
    val sources = (books + terms.flatMap { it.books.orEmpty() }).distinct()
    val glossary = buildGlossary(system, terms, books, glossaryEntities(booksRoot.resolve("rules"), sources, folders))
    booksRoot.resolve("library/glossary.json").writeText(glossaryJson(glossary))
    return glossarySummary(glossary)
}
