package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals

// A book's spell drafted beside a reviewed spell of the rules with the same text: every mechanic the reviewed spell
// has is copied, an activation or none, and its classes where the book prints an empty class list.
class ReviewedSpellDraftTest {
    private val fixtures = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/encodings")

    // Made-up spells: one whose header lists no class, one listing the wizard, one with mechanics written by hand.
    private val book = """
        Hearth Call
        Level 2 Conjuration ()
        Casting Time: 1 hour
        Range: Touch
        Components: V, S
        Duration: Instantaneous
        A loyal hound answers your call and stays by your side.
        Lantern Ring
        Level 3 Evocation (Wizard)
        Casting Time: 10 minutes
        Range: Self
        Components: V
        Duration: 8 hours
        A ring of lanterns lights the ground around you until your next fight.
        Copper Spark
        Level 1 Evocation (Wizard)
        Casting Time: Action
        Range: 60 feet
        Components: V
        Duration: Instantaneous
        A spark deals 1d6 lightning damage to one creature you can see.
    """.trimIndent()

    // The reviewed spells: a companion and a scene with no activation, and one whose text the hand-written mechanics share.
    private val reviewed = """
        - id: fixture:spell/hearth-call
          name: Hearth Call
          level: 2
          school: conjuration
          classes: [fixture:class/cleric]
          castingTime: 1 hour
          range: Touch
          components: V, S
          duration: instantaneous
          text: A loyal hound answers your call and stays by your side.
          automation: partial
          outOfCombat: castingTime
          companion: { companion: fixture:monster/hound, monster: true }
        - id: fixture:spell/lantern-ring
          name: Lantern Ring
          level: 3
          school: evocation
          classes: [fixture:class/cleric]
          castingTime: 10 minutes
          range: Self
          components: V
          duration: { minutes: 480 }
          text: A ring of lanterns lights the ground around you until your next fight.
          automation: partial
          scene:
            cost: [action, slot]
            targeting: { self: true }
            resolution: { kind: automatic, effects: [] }
          outOfCombat: castingTime
        - id: fixture:spell/copper-spark
          name: Copper Spark
          level: 1
          school: evocation
          classes: [fixture:class/wizard]
          castingTime: Action
          range: 60 feet
          components: V
          duration: instantaneous
          text: A spark deals 1d6 lightning damage to one creature you can see.
          automation: full
          activation:
            cost: [action, slot]
            targeting: { creatures: 1, range: 60, side: enemy }
            resolution: { kind: automatic, damage: [{ amount: { dice: 1d6 }, type: lightning }] }
    """.trimIndent()

    private val handWritten = """
        {"copper-spark": {"mechanics": {"automation": "partial", "activation": {"cost": ["action", "slot"], "targeting": {"creatures": 1, "range": 60, "side": "enemy"}, "resolution": {"kind": "automatic", "damage": [{"amount": {"dice": "1d6"}, "type": "lightning"}]}}}}}
    """.trimIndent()

    private class Drafted(val code: Int, val out: String, val drafts: Map<String, Value.Mapping>)

    private fun draft(): Drafted {
        val root = createTempDirectory("reviewed").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        root.resolve("plugins/rules/fixture/spells/reviewed.yaml").writeText(reviewed + "\n")
        val input = root.resolve("book.txt").apply { writeText(book + "\n") }
        val encodings = root.resolve("encodings.json").apply { writeText(handWritten) }
        val books = root.resolve("books").apply { mkdirs() }
        val out = StringBuilder()
        val code = ImportCommandLine(out, StringBuilder()).run(
            listOf("draft", "--books", books.path, "--plugin", "lantern-book", "--kind", "spells", "--requires", "fixture") +
                listOf("--input", input.path, "--encodings", encodings.path),
        )
        val folder = books.resolve("import/lantern-book/spells")
        val drafts = folder.listFiles { file -> file.name.endsWith(".yaml") }.orEmpty().associate { it.nameWithoutExtension to readYamlValue(it.readText()) as Value.Mapping }
        return Drafted(code, out.toString(), drafts)
    }

    private fun Value.Mapping.entry(): Value.Mapping = this["entry"] as Value.Mapping

    private fun Value.Mapping.keys(): List<String> = entries.map { it.first }

    @Test
    fun `a reviewed spell with no activation lends every mechanic it has and the draft is told so`() {
        // Given
        val expected = listOf(
            listOf("encoded", "mechanics reused from fixture:spell/hearth-call", "automation, outOfCombat, companion"),
            listOf("encoded", "mechanics reused from fixture:spell/lantern-ring", "automation, scene, outOfCombat"),
        )

        // When
        val drafted = draft()
        val actual = listOf("hearth-call", "lantern-ring").map { slug ->
            val file = drafted.drafts.getValue(slug)
            val mechanics = file.entry().keys().dropWhile { it != "automation" }
            listOf((file["status"] as Value.Text).text, (file["notes"] as Value.Sequence).items.joinToString { (it as Value.Text).text }, mechanics.joinToString())
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book spell with an empty class list takes the reviewed spell's classes and one listing its own keeps them`() {
        // Given
        val expected = listOf(listOf("fixture:class/cleric"), listOf("fixture:class/wizard"))

        // When
        val drafted = draft()
        val actual = listOf("hearth-call", "lantern-ring").map { slug ->
            (drafted.drafts.getValue(slug).entry()["classes"] as Value.Sequence).items.map { (it as Value.Text).text }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only drafts whose mechanics were copied count as reused, not one whose mechanics were written by hand`() {
        // Given
        val expected = listOf(0, "With mechanics: 3", "Reused from reviewed entries: 2", "mechanics written by hand")

        // When
        val drafted = draft()
        val lines = drafted.out.lines()
        val hand = (drafted.drafts.getValue("copper-spark")["notes"] as Value.Sequence).items.joinToString { (it as Value.Text).text }
        val actual = listOf(drafted.code, lines.first { it.startsWith("With mechanics:") }, lines.first { it.startsWith("Reused") }, hand)

        // Then
        assertEquals(expected, actual)
    }
}
