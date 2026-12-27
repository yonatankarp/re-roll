package com.yonatankarp.reroll.importer.glossary

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readJsonValue
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// The glossary index built from a made-up books folder's rules plugins.
class GlossaryTest {
    private val fixture = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/glossary")

    private fun text(value: Value?): String = (value as Value.Text).text

    private fun texts(value: Value?): List<String> = (value as Value.Sequence).items.map(::text)

    // The fixture's system, books, folders and terms, as `terms.json` gives them.
    private class Input(val system: String, val books: List<String>, val folders: List<String>, val terms: List<GlossaryTerm>)

    private fun input(): Input {
        val json = readJsonValue(fixture.resolve("terms.json").readText()) as Value.Mapping
        val terms = (json["terms"] as Value.Sequence).items.map { term ->
            term as Value.Mapping
            GlossaryTerm(text(term["id"]), text(term["entity"]), term["books"]?.let(::texts))
        }
        return Input(text(json["system"]), texts(json["books"]), texts(json["folders"]), terms)
    }

    private fun booksBefore(): File = createTempDirectory("books").toFile().also {
        fixture.resolve("before").copyRecursively(it)
        it.resolve("library").mkdirs()
    }

    // Each term from the first book with its entity and a heading: a term's own books, an empty or unlisted library
    // passed over, a heading with no section missing, the later of two entities with one id, unscanned folders, books
    // and files left out, an index-like id listed first.
    @Test
    fun `the glossary file and its summary are what the old importer wrote`() {
        // Given
        val books = booksBefore()
        val input = input()
        val expected = fixture.resolve("glossary.json").readText() to fixture.resolve("summary.txt").readText().trimEnd()

        // When
        val summary = writeGlossary(books, input.system, input.terms, input.books, input.folders)

        // Then
        assertEquals(expected, books.resolve("library/glossary.json").readText() to summary)
    }

    // The old importer read a folder in the order the file system lists it, so which of two files giving one id won
    // varied by machine; the files are read in name order, the later name's entity kept.
    @Test
    fun `a folder's files are read in name order`() {
        // Given
        val rules = createTempDirectory("rules").toFile()
        val folder = rules.resolve("ember/rule-terms").apply { mkdirs() }
        folder.resolve("b.yaml").writeText("id: ember:rule-term/first\nlibrary: [ember/0002-b#b]\n")
        folder.resolve("a.yaml").writeText("id: ember:rule-term/first\nlibrary: [ember/0001-a#a]\n")
        val expected = listOf(
            GlossaryEntity("ember:rule-term/first", "rule-terms/a.yaml", listOf("ember/0001-a#a")),
            GlossaryEntity("ember:rule-term/first", "rule-terms/b.yaml", listOf("ember/0002-b#b")),
        )

        // When
        val entities = glossaryEntities(rules, listOf("ember"), listOf("rule-terms"))

        // Then
        assertEquals(expected, entities)
    }

    @Test
    fun `a glossary whose every term is explained tells none missing`() {
        // Given
        val entities = listOf(GlossaryEntity("ember:rule-term/first", "rule-terms/core.yaml", listOf("ember/0001-first#first")))

        // When
        val summary = glossarySummary(buildGlossary("ember-rules", listOf(GlossaryTerm("rule:first", "rule-term/first")), listOf("ember"), entities))

        // Then
        assertEquals("glossary: 1 terms from ember; none for -", summary)
    }

    @Test
    fun `a glossary with no terms is an empty file`() {
        // When
        val glossary = buildGlossary("ember-rules", emptyList(), listOf("ember"), emptyList())

        // Then
        assertEquals("{\n  \"system\": \"ember-rules\",\n  \"terms\": {},\n  \"missing\": []\n}\n" to "glossary: 0 terms from ; none for -", glossaryJson(glossary) to glossarySummary(glossary))
    }

    @Test
    fun `with no books every term is missing`() {
        // Given
        val terms = listOf(
            GlossaryTerm("condition:wobbly", "condition/wobbly"), GlossaryTerm("rule:luck", "rule-term/lucks-edge"),
            GlossaryTerm("rule:nowhere", "rule-term/nowhere"),
        )
        val expected = listOf("condition:wobbly", "rule:luck", "rule:nowhere")

        // When
        val actual = buildGlossary("test", terms, emptyList(), emptyList()).missing

        // Then
        assertEquals(expected, actual)
    }
}
