package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's spell drafted under `--no-own-reuse`: the book's own rules lend it no mechanics, so it is drafted from its
// print alone, while the book's own class is still found by its name; without the flag the own rules lend as before.
class DraftNoOwnReuseTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")

    // A made-up spell of a made-up class the book's own rules hold.
    private val book = """
        Ember Thread
        Level 1 Evocation (Lantern Knight)
        Casting Time: Action
        Range: 30 feet
        Components: V
        Duration: Instantaneous
        A thread of embers deals fire damage to one creature you can see.
    """.trimIndent()

    private val ownSpell = """
        - id: lantern-book:spell/ember-thread
          name: Ember Thread
          level: 1
          school: evocation
          classes: [lantern-book:class/lantern-knight]
          castingTime: Action
          range: 30 feet
          components: V
          duration: instantaneous
          text: A thread of embers deals fire damage to one creature you can see.
          automation: full
          activation:
            cost: [action, slot]
            targeting: { creatures: 1, range: 30, side: enemy }
            resolution: { kind: automatic, damage: [{ amount: { dice: 1d6 }, type: fire }] }
    """.trimIndent() + "\n"

    private val ownClass =
        "- { id: lantern-book:class/lantern-knight, name: Lantern Knight, hitDie: d10, primaryAbilities: [str], " +
            "savingThrows: [str], weapons: [simple], armor: [], levels: [{ level: 1 }] }\n"

    private class Drafted(val code: Int, val out: String, val draft: Value.Mapping)

    // The book's spell drafted beside its own rules, which hold the spell and its class, with [flags] added.
    private fun draftedBesideItsOwnRules(vararg flags: String): Drafted {
        val root = createTempDirectory("own-reuse").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        val books = root.resolve("books")
        val own = books.resolve("rules/lantern-book").apply { mkdirs() }
        own.resolve("plugin.yaml").writeText(
            "id: lantern-book\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: private\nrequires:\n  - plugin: fixture\n    version: ^1\n",
        )
        own.resolve("spells").apply { mkdirs() }.resolve("core.yaml").writeText(ownSpell)
        own.resolve("classes").apply { mkdirs() }.resolve("core.yaml").writeText(ownClass)
        val input = root.resolve("book.txt").apply { writeText(book + "\n") }
        val encodings = root.resolve("encodings.json").apply { writeText("{}") }
        val out = StringBuilder()
        val code = ImportCommandLine(out, StringBuilder()).run(
            listOf("draft", "--books", books.path, "--plugin", "lantern-book", "--kind", "spells", "--requires", "fixture") +
                listOf("--input", input.path, "--encodings", encodings.path) + flags,
        )
        val draft = readYamlValue(books.resolve("import/lantern-book/spells/ember-thread.yaml").readText()) as Value.Mapping
        return Drafted(code, out.toString(), draft)
    }

    private fun Drafted.summary(): List<Any> {
        val entry = draft["entry"] as Value.Mapping
        return listOf(
            code,
            (draft["status"] as Value.Text).text,
            out.lines().first { it.startsWith("Reused") },
            (draft["notes"] as Value.Sequence?)?.items.orEmpty().joinToString { (it as Value.Text).text },
            (entry["classes"] as Value.Sequence).items.joinToString { (it as Value.Text).text },
            "activation" in entry.entries.map { it.first },
        )
    }

    @Test
    fun `under no own reuse a spell the book's own rules hold is drafted from its print alone with its own class found`() {
        // Given
        val expected = listOf(0, "textOnly", "Reused from reviewed entries: 0", "", "lantern-book:class/lantern-knight", false)

        // When
        val actual = draftedBesideItsOwnRules("--no-own-reuse").summary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without the flag the book's own rules lend the spell its mechanics`() {
        // Given
        val expected = listOf(
            0, "encoded", "Reused from reviewed entries: 1", "mechanics reused from lantern-book:spell/ember-thread", "lantern-book:class/lantern-knight", true,
        )

        // When
        val actual = draftedBesideItsOwnRules().summary()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no own reuse is read as a flag and refused given a value or misspelt`() {
        // Given
        val commandLine = ImportCommandLine(StringBuilder(), StringBuilder())
        val draft = listOf("draft", "--plugin", "lantern-book", "--kind", "spells", "--input", "book.txt")
        val expected = listOf(null, null, true)

        // When
        val actual = listOf(
            commandLine.invocationOf(draft + "--no-own-reuse=yes"),
            commandLine.invocationOf(draft + "--no-own-reused"),
            commandLine.invocationOf(draft + "--no-own-reuse")?.flags?.contains("no-own-reuse"),
        )

        // Then
        assertEquals(expected, actual)
    }
}
