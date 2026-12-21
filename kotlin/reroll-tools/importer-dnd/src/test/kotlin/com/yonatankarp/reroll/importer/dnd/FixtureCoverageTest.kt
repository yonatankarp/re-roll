package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The parsers' tests read many invented entries in one test, so an entry a fixture loses, or one no test
// names any more, would keep every test passing: each fixture keeps its count, each entry has the oracle's read, and
// each is named by a test that reads it.
class FixtureCoverageTest {
    private val repository = File(System.getProperty("reroll.repository"))
    private val fixtures = File(repository, "kotlin/testing/importer")
    private val tests = File(repository, "kotlin/reroll-tools/importer-dnd/src/test/kotlin/com/yonatankarp/reroll/importer/dnd")

    // An invented fixture: its entries, the oracle's reads of them, and the tests that read them.
    private class Fixture(val entries: String, val reads: String, val tests: List<String>)

    private val all = listOf(
        Fixture("reactions/entries.json", "reactions/read.json", listOf("ReactionTriggersTest", "ReactionResponsesTest", "OlderReactionsTest")),
        Fixture("oneoffs/riders.json", "oneoffs/riders.read.json", listOf("RiderEffectsTest")),
        Fixture("oneoffs/traits.json", "oneoffs/traits.read.json", listOf("OneOffTraitsTest")),
        Fixture("oneoffs/reactions.json", "oneoffs/reactions.read.json", listOf("OneOffReactionsTest")),
        Fixture("oneoffs/actions.json", "oneoffs/actions.read.json", listOf("OneOffActionsTest")),
        Fixture("oneoffs/legendary.json", "oneoffs/legendary.read.json", listOf("OneOffLegendaryTest")),
        Fixture("readers/saves.json", "readers/saves.read.json", listOf("SaveReaderTest")),
        Fixture("readers/attacks.json", "readers/attacks.read.json", listOf("AttackReaderTest")),
        Fixture("monsters/traits.json", "monsters/traits.read.json", listOf("TraitsTest")),
        Fixture("monsters/casts.json", "monsters/casts.read.json", listOf("SpellBookTest")),
        Fixture("spells/durations.json", "spells/durations.read.json", listOf("SpellDurationTest")),
        Fixture("spells/entries.json", "spells/entries.read.json", listOf("SplitSpellsTest")),
    )

    private val ORIGINS = listOf("species", "species-traits", "backgrounds", "feats", "feat-features")

    // The class parsers' reads of each invented page, and the test that reads each.
    private val CLASSES = ClassesPage.PAGES.flatMap { page -> ClassesPage.PARSERS.map { page to it } }

    // The equipment parsers' reads of each invented page, and the test that reads each.
    private fun equipmentTest(parser: String) = if (parser == "magic-items") "MagicItemsTest" else "EquipmentTest"

    private fun classTest(parser: String) = when {
        parser.startsWith("classes") -> "ClassesTest"
        parser.startsWith("subclasses") -> "SubclassesTest"
        else -> "ClassFeaturesTest"
    }

    // The names each test quotes, under each read it compares: a page's by page and parser ("ember-classes, classes"),
    // the origins page's by parser alone.
    private fun namedByRead(test: String): Map<String, Set<String>> = File(tests, "$test.kt").readText().split("@Test").flatMap { block ->
        val quoted = Regex(""""([^"]*)"""").findAll(block).map { it.groupValues[1] }.toSet()
        Regex("""Page\.expected\(("[^"]+"(?:, "[^"]+")?)""").findAll(block).map { it.groupValues[1].replace("\"", "") to quoted }.toList()
    }.groupBy({ it.first }, { it.second }).mapValues { (_, names) -> names.flatten().toSet() }

    private fun names(file: String): Set<String> = ((readYamlValue(File(fixtures, file).readText()) as Value.Mapping).entries.map { it.first }).toSet()

    @Test
    fun `each fixture keeps its entries`() {
        // Given
        val expected = listOf(61, 14, 45, 4, 72, 13, 51, 31, 60, 22, 28, 29, 9, 6, 10, 5, 11, 11) +
            listOf(3, 3, 7, 8, 29, 0, 0, 1, 1, 21, 0, 0, 2, 2, 18, 1, 1, 0, 0, 1) + listOf(30, 7, 22) + 14

        // When
        val bestiary = (readYamlValue(File(fixtures, "monsters/ember-bestiary.json").readText()) as Value.Sequence).items.size
        val actual = all.map { names(it.entries).size } + bestiary + ORIGINS.map { OriginsPage.expectedSlugs(it).size } +
            CLASSES.map { (page, parser) -> ClassesPage.expectedSlugs(page, parser).size } +
            EquipmentPage.READS.map { (page, parser) -> EquipmentPage.expectedSlugs(page, parser).size } +
            CompanionsPage.expectedSlugs("ember-kennel", "companions").size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every entry has the oracle's read`() {
        // Given
        val expected = all.map { names(it.entries) }

        // When
        val actual = all.map { names(it.reads) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every entry is named by a test that reads it`() {
        // Given
        val expected = all.map { names(it.entries) } + listOf(Bestiary.expectedSlugs.toSet()) + ORIGINS.map { OriginsPage.expectedSlugs(it).toSet() } +
            CLASSES.map { (page, parser) -> ClassesPage.expectedSlugs(page, parser).toSet() } +
            EquipmentPage.READS.map { (page, parser) -> EquipmentPage.expectedSlugs(page, parser).toSet() } +
            listOf(CompanionsPage.expectedSlugs("ember-kennel", "companions").toSet())

        // When
        val named = { names: Set<String>, sources: List<String> ->
            val text = sources.joinToString("\n") { File(tests, "$it.kt").readText() }
            names.filter { "\"$it\"" in text }.toSet()
        }
        val actual = all.map { named(names(it.entries), it.tests) } + listOf(named(Bestiary.expectedSlugs.toSet(), listOf("MonsterBlocksTest"))) +
            ORIGINS.map { parser -> OriginsPage.expectedSlugs(parser).toSet().intersect(namedByRead("OriginsTest")[parser].orEmpty()) } +
            CLASSES.map { (page, parser) ->
                ClassesPage.expectedSlugs(page, parser).toSet().intersect(namedByRead(classTest(parser))["$page, $parser"].orEmpty())
            } +
            EquipmentPage.READS.map { (page, parser) ->
                EquipmentPage.expectedSlugs(page, parser).toSet().intersect(namedByRead(equipmentTest(parser))["$page, $parser"].orEmpty())
            } +
            listOf(CompanionsPage.expectedSlugs("ember-kennel", "companions").toSet().intersect(namedByRead("CompanionsTest")["ember-kennel, companions"].orEmpty()))

        // Then
        assertEquals(expected, actual)
    }

    // The invented spell book is drafted and checked whole, its drafts and the check's lines compared as files, so a spell
    // or an encoding lost from both the fixture and the oracle's output would go unseen: each keeps its count.
    @Test
    fun `the invented spell book keeps its spells encodings and drafts`() {
        // Given
        val expected = listOf(38, 32, 37, 4)

        // When
        val encodings = File(fixtures, "encodings")
        val actual = listOf(
            SpellImportKind.split(File(encodings, "ember-spells.txt").readText()).size,
            names("encodings/ember-spells.encodings.json").size,
            File(encodings, "drafted").list().orEmpty().size,
            File(encodings, "check/rules").list().orEmpty().size,
        )

        // Then
        assertEquals(expected, actual)
    }
}
