package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.draft.ParsedEntry
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The invented class pages with one thing changed: a shape no page holds whole, each read as recorded over the same
// edited page, or as the port chooses where the plan records a difference (the review on re-roll#282).
class ClassPageEdgesTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    private fun aPage(name: String, printed: String, edited: String) = File(pages, "$name.html").readText().replace(printed, edited)

    private fun entryOf(entries: List<ParsedEntry>, slug: String) = entries.first { it.slug == slug }.entry as Value.Mapping

    private fun Value?.items() = (this as Value.Sequence).items.map { it as Value.Mapping }

    private fun Value?.texts() = (this as Value.Sequence).items.map { (it as Value.Text).text }

    private fun Value?.numbers() = (this as Value.Sequence).items.map { (it as Value.Number).number }

    // The skills a class's first level offers to choose from.
    private fun skillsOffered(entry: Value.Mapping) = entry["levels"].items().first()["choices"].items().first()["from"].texts()

    private val hexRow = "<tr><td>4</td><td>+2</td><td></td><td>2d8</td><td>3</td><td>2</td><td>3</td></tr>"

    @Test
    fun `a chapter feature at a level past the largest int is read with that level, not the page refused`() {
        // Given
        val page = aPage("ember-classes", "Level 6: Soot Step", "Level 99999999999: Soot Step")
        val expected = "ashwarden-path-of-soot-soot-step-99999999999"

        // When
        val actual = parseFeaturesFromHtml(page, "ember-classes").map { it.slug }.firstOrNull { it.endsWith("99999999999") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's feature at a level past the largest int is read with that level, not the page refused`() {
        // Given
        val page = aPage("ember-options", "When you reach 6th level", "When you reach 99999999999th level")
        val expected = listOf(
            "druid-circle-of-smolder-circle-spells", "druid-circle-of-smolder-smolder-sight", "druid-circle-of-smolder-banked-fire",
            "druid-circle-of-smolder-ash-cloak", "druid-circle-of-smolder-ash-cloak-14", "druid-circle-of-smolder-circle-spells-null",
            "druid-circle-of-smolder-blaze", "druid-circle-of-soot-soot-sight", "druid-circle-of-soot-soot-step", "druid-circle-of-soot-soot-storm",
            "monk-way-of-cinders-cinder-step", "monk-way-of-cinders-cinder-fist", "monk-way-of-cinders-cinder-calm",
            "warlock-ember-pact", "warlock-pact-of-flame", "warlock-pact-of-ash", "warlock-hex-reach", "warlock-sear", "warlock-sear-2",
            "sootling-soot-lungs", "feat-smokewise",
        )

        // When
        val actual = parseFeaturesFromHtml(page, "ember-options").map { it.slug }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class printed among a book's chapters with a bracket in its name is still read`() {
        // Given
        val page = aPage("ember-classes", "Ashwarden", "Ash(warden")
        val expected = listOf("ash-warden", "kilnguard", "hexweaver")

        // When
        val actual = parseClassesFromHtml(page, "ember-classes", null).map { it.slug }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older subclass's feature takes its level from its first line before a level its text names`() {
        // Given
        val page = aPage("ember-options", "<p>You blaze.</p>", "<p>You blaze, and brighter from 14th level.</p>")
        val expected = 3.0

        // When
        val subclass = entryOf(parseSubclassesFromHtml(page, "ember-options", null), "druid-circle-of-smolder")
        val actual = subclass["levels"].items().first { "ember-options:feature/druid-circle-of-smolder-blaze" in it["grants"].texts() }["level"]
            .let { (it as Value.Number).number }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older subclass's feature whose whole text is its first line takes that line's level`() {
        // Given
        val page = aPage("ember-options", "<p>At 14th level, the cloak thickens.</p>", "<p>14th-level Circle of Smolder feature</p>")
        val expected = listOf("druid-circle-of-smolder-ash-cloak", "druid-circle-of-smolder-ash-cloak-14")

        // When
        val actual = parseFeaturesFromHtml(page, "ember-options").map { it.slug }.filter { it.startsWith("druid-circle-of-smolder-ash-cloak") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older subclass's feature at a level too long for a number tells its name apart as infinite`() {
        // Given
        val page = aPage("ember-options", "<p>At 14th level, the cloak thickens.</p>", "<p>At ${"9".repeat(400)}th level, the cloak thickens.</p>")
        val expected = listOf("druid-circle-of-smolder-ash-cloak", "druid-circle-of-smolder-ash-cloak-Infinity")

        // When
        val actual = parseFeaturesFromHtml(page, "ember-options").map { it.slug }.filter { it.startsWith("druid-circle-of-smolder-ash-cloak") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill line with no colon chooses from every skill, whatever it names`() {
        // Given
        val page = aPage("ember-classes", "<td>Choose any 3 skills</td>", "<td>Choose any 3 skills, such as Arcana or History</td>")
        val expected = listOf(
            "acrobatics", "animalHandling", "arcana", "athletics", "deception", "history", "insight", "intimidation", "investigation",
            "medicine", "nature", "perception", "performance", "persuasion", "religion", "sleightOfHand", "stealth", "survival",
        )

        // When
        val actual = skillsOffered(entryOf(parseClassesFromHtml(page, "ember-classes", null), "hexweaver"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a skill line keeps only the skills it names, not a word every object answers to`() {
        // Given
        val page = aPage("ember-classes", "Insight, Smithing, Animal Handling", "Insight, Constructor, Animal Handling")
        val expected = listOf("athletics", "insight", "animalHandling", "survival")

        // When
        val actual = skillsOffered(entryOf(parseClassesFromHtml(page, "ember-classes", null), "ashwarden"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell's name is the line before its level and school with a page number between them left out`() {
        // Given
        val page = aPage("ember-classes", "<h2 id=\"ember-hex\">Ember Hex</h2>\n", "<h2 id=\"ember-hex\">Ember Hex</h2>\n<p>12</p>\n")
        val expected = listOf("ember-classes:spell/ember-hex", "fixture:spell/fire-bolt", "fixture:spell/hex-mark")

        // When
        val actual = entryOf(parseClassesFromHtml(page, "ember-classes", ClassesPage.knownIds), "hexweaver")["spellList"].texts()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with a chapter of its own and a bracket in its name still lists its spells`() {
        // Given
        val page = aPage("ember-classes", "Hexweaver", "Hex(weaver")
        val expected = listOf("ember-classes:spell/ember-hex", "fixture:spell/fire-bolt", "fixture:spell/hex-mark")

        // When
        val actual = entryOf(parseClassesFromHtml(page, "ember-classes", ClassesPage.knownIds), "hex-weaver")["spellList"].texts()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a table whose caption ends with the class's spells but names no spell level is no spell list`() {
        // Given
        val page = aPage("ember-classes", "<caption>Hexweaver Spells by Whim</caption>", "<caption>Favourite Hexweaver Spells</caption>")
        val expected = "spell list names not found: Unknown Whisper, Lost Ember"

        // When
        val actual = parseClassesFromHtml(page, "ember-classes", ClassesPage.knownIds).first { it.slug == "hexweaver" }.notes.last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a pact slot level that is no spell level stores no empty slots below the pact's and is noted`() {
        // Given
        val printed = listOf("x", "2.5", "99999999999")
        val expected = printed.map { listOf(2.0) to "pact slot levels that are no spell level, stored with no empty slots below: $it" }

        // When
        val actual = printed.map { level ->
            val page = aPage("ember-classes", hexRow, hexRow.replace("<td>2</td><td>3</td></tr>", "<td>2</td><td>$level</td></tr>"))
            val hexweaver = parseClassesFromHtml(page, "ember-classes", null).first { it.slug == "hexweaver" }
            (hexweaver.entry as Value.Mapping)["levels"].items().last()["slots"].numbers() to hexweaver.notes.last()
        }

        // Then
        assertEquals(expected, actual)
    }
}
