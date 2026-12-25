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

    private fun draft(book: String = this.book, reviewed: String = this.reviewed, hand: String = handWritten): Drafted {
        val root = createTempDirectory("reviewed").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        root.resolve("plugins/rules/fixture/spells/reviewed.yaml").writeText(reviewed + "\n")
        val input = root.resolve("book.txt").apply { writeText(book + "\n") }
        val encodings = root.resolve("encodings.json").apply { writeText(hand) }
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

    // A made-up spell printed with no class, which the book's own rules and srd52 both hold with the same text.
    private val twiceHeld = """
        Ember Thread
        Level 1 Evocation ()
        Casting Time: Action
        Range: 30 feet
        Components: V
        Duration: Instantaneous
        A thread of embers deals fire damage to one creature you can see.
    """.trimIndent()

    private fun heldAs(plugin: String, classId: String, dice: String) = """
        - id: $plugin:spell/ember-thread
          name: Ember Thread
          level: 1
          school: evocation
          classes: [$classId]
          castingTime: Action
          range: 30 feet
          components: V
          duration: instantaneous
          text: A thread of embers deals fire damage to one creature you can see.
          automation: full
          activation:
            cost: [action, slot]
            targeting: { creatures: 1, range: 30, side: enemy }
            resolution: { kind: automatic, damage: [{ amount: { dice: $dice }, type: fire }] }
    """.trimIndent() + "\n"

    private fun plugin(folder: File, id: String, distribution: String) = folder.apply { mkdirs() }.resolve("plugin.yaml")
        .writeText("id: $id\nkind: rules\nversion: 1.0.0\nsdk: ^1\nsystem: dnd5.5e@^1\ndistribution: $distribution\nrequires:\n  - plugin: fixture\n    version: ^1\n")

    @Test
    fun `a spell the book's own rules and srd52 both hold with the same text takes the book's own mechanics and classes`() {
        // Given
        val root = createTempDirectory("twice").toFile()
        fixtures.resolve("plugins").copyRecursively(root.resolve("plugins"))
        val books = root.resolve("books")
        plugin(root.resolve("plugins/rules/srd52"), "srd52", "shipped")
        root.resolve("plugins/rules/srd52/spells").apply { mkdirs() }.resolve("core.yaml").writeText(heldAs("srd52", "fixture:class/cleric", "2d6"))
        plugin(books.resolve("rules/lantern-book"), "lantern-book", "private")
        books.resolve("rules/lantern-book/spells").apply { mkdirs() }.resolve("core.yaml").writeText(heldAs("lantern-book", "fixture:class/wizard", "1d6"))
        val input = root.resolve("book.txt").apply { writeText(twiceHeld + "\n") }
        val encodings = root.resolve("encodings.json").apply { writeText("{}") }
        val expected = listOf(0, "mechanics reused from lantern-book:spell/ember-thread", "[fixture:class/wizard]", "1d6")

        // When
        val code = ImportCommandLine(StringBuilder(), StringBuilder()).run(
            listOf("draft", "--books", books.path, "--plugin", "lantern-book", "--kind", "spells", "--requires", "fixture,srd52") +
                listOf("--input", input.path, "--encodings", encodings.path),
        )
        val file = readYamlValue(books.resolve("import/lantern-book/spells/ember-thread.yaml").readText()) as Value.Mapping
        val entry = file.entry()
        val damage = (((entry["activation"] as Value.Mapping)["resolution"] as Value.Mapping)["damage"] as Value.Sequence).items.single() as Value.Mapping
        val actual = listOf(
            code,
            (file["notes"] as Value.Sequence).items.joinToString { (it as Value.Text).text },
            (entry["classes"] as Value.Sequence).items.joinToString(prefix = "[", postfix = "]") { (it as Value.Text).text },
            ((damage["amount"] as Value.Mapping)["dice"] as Value.Text).text,
        )

        // Then
        assertEquals(expected, actual)
    }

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

    // Made-up spells whose reviewed printings play nothing: one for outside a fight with a costly component, one left
    // out with only its automation, and one held for a scene.
    private val toldBook = """
        Quiet Latch
        Level 2 Abjuration (Wizard)
        Casting Time: Action
        Range: Touch
        Components: V, S, M (silver dust worth 25+ GP, which the spell consumes)
        Duration: Until dispelled
        A closed door you touch stays shut against anyone but you.
        Hazy Outline
        Level 2 Illusion (Wizard)
        Casting Time: Action
        Range: Self
        Components: V
        Duration: Concentration, up to 1 minute
        Your outline wavers, and attackers find you hard to pin down.
        Lantern Ring
        Level 3 Evocation (Wizard)
        Casting Time: 10 minutes
        Range: Self
        Components: V
        Duration: 8 hours
        A ring of lanterns lights the ground around you until your next fight.
    """.trimIndent()

    private val toldReviewed = """
        - id: fixture:spell/quiet-latch
          name: Quiet Latch
          level: 2
          school: abjuration
          classes: [fixture:class/wizard]
          castingTime: Action
          range: Touch
          components: V, S, M (silver dust worth 25+ GP, which the spell consumes)
          material: { costGp: 25, consumedGp: 25 }
          duration: { text: Until dispelled }
          text: A closed door you touch stays shut against anyone but you.
          outOfCombat: utility
          automation: full
        - id: fixture:spell/hazy-outline
          name: Hazy Outline
          level: 2
          school: illusion
          classes: [fixture:class/wizard]
          castingTime: Action
          range: Self
          components: V
          duration: { concentration: true, minutes: 1 }
          text: Your outline wavers, and attackers find you hard to pin down.
          automation: partial
    """.trimIndent() + "\n" + reviewed.lines().dropWhile { !it.endsWith("spell/lantern-ring") }.takeWhile { !it.endsWith("spell/copper-spark") }.joinToString("\n")

    @Test
    fun `a reviewed spell lending only its automation, its use outside a fight or its components' cost drafts text only, one with a scene does not`() {
        // Given
        val expected = listOf(
            listOf("textOnly", "full", "mechanics reused from fixture:spell/quiet-latch"),
            listOf("textOnly", "partial", "mechanics reused from fixture:spell/hazy-outline"),
            listOf("encoded", "partial", "mechanics reused from fixture:spell/lantern-ring"),
        )

        // When
        val drafted = draft(toldBook, toldReviewed)
        val actual = listOf("quiet-latch", "hazy-outline", "lantern-ring").map { slug ->
            val file = drafted.drafts.getValue(slug)
            listOf(file["status"], file.entry()["automation"], (file["notes"] as Value.Sequence).items.single()).map { (it as Value.Text).text }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Mechanics written by hand for the made-up Copper Spark: one set for outside a fight alone, and one with its activation.
    private val handOutsideAFight = """{"copper-spark": {"mechanics": {"automation": "partial", "outOfCombat": "utility"}}}"""

    @Test
    fun `mechanics written by hand for outside a fight alone draft text only, ones with an activation are encoded`() {
        // Given
        val expected = listOf("textOnly", "encoded")

        // When
        val actual = listOf(handOutsideAFight, handWritten).map { hand ->
            (draft(hand = hand).drafts.getValue("copper-spark")["status"] as Value.Text).text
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
