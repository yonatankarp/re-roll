package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import com.yonatankarp.reroll.kernel.content.ContentId
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// The spells of a book's rules found by name among invented printings (`monsters/printings.content.json`, the ids in
// the order written), beside what the lookup gave (`monsters/printings.json`), and the rules' answers recorded for the
// invented bestiary and casts.
class RulesSpellsTest {
    private val folder = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/monsters")
    private val content = (readYamlValue(File(folder, "printings.content.json").readText()) as Value.Sequence).items.map { it as Value.Mapping }
    private val looked = readYamlValue(File(folder, "printings.json").readText()) as Value.Mapping
    private val ids = content.map { checkNotNull(ContentId.parse((it["id"] as Value.Text).text)) }
    private val printings = RulesSpells(ids) { id -> content.firstOrNull { it["id"] == Value.Text("$id") }?.let(::yamlOf) }

    private fun written(id: String): String = jsonText(content.first { it["id"] == Value.Text(id) })

    private fun recorded(seam: String): List<Value.Mapping> = listOf("ember-bestiary.rules.json", "casts.rules.json").flatMap { file ->
        (readYamlValue(File(folder, file).readText()) as Value.Sequence).items.map { it as Value.Mapping }.filter { it["seam"] == Value.Text(seam) }
    }

    @Test
    fun `a spell is its printing with an activation, read with the defaults its file leaves out in the schema's order`() {
        // Given
        val expected = jsonText(looked["Ash Lance"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name finds the spell whose slug it makes`() {
        // Given
        val expected = jsonText(looked["ASH  lance!"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("ASH  lance!") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two printings with an activation the first is the spell`() {
        // Given
        val expected = jsonText(looked["Cinder Veil"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Cinder Veil") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of printings with no activation the first is the spell`() {
        // Given
        val expected = jsonText(looked["Quiet Hum"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Quiet Hum") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name no spell has finds none`() {
        // Given
        val expected = jsonText(looked["Nothing Here"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Nothing Here") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry of another kind by the name is no spell`() {
        // Given
        val expected = jsonText(looked["Lone Feat"] ?: Value.Null)

        // When
        val actual = jsonText(printings.spell("Lone Feat") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing the schema refuses is the spell as its file writes it`() {
        // Given
        val expected = written("a-book:spell/wild-surge")

        // When
        val actual = jsonText(printings.spell("Wild Surge") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing the schema refuses keeps its place before a later one`() {
        // Given
        val expected = written("a-book:spell/stray-key")

        // When
        val actual = jsonText(printings.spell("Stray Key") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing at the edge of what the schema takes is read through it`() {
        // Given
        val names = listOf(
            "Even Cost", // a cost the list of costs takes
            "Ninth Bell", // the highest level there is
        )
        val expected = names.map { jsonText(looked[it] ?: Value.Null) }

        // When
        val actual = names.map { jsonText(printings.spell(it) ?: Value.Null) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a printing the schema refuses for any one flaw is the spell as its file writes it`() {
        // Given
        val refused = listOf(
            "Odd Cost" to "a-book:spell/odd-cost", // one item of a list no option takes
            "Endless Hum" to "a-book:spell/endless-hum", // a word no literal is
            "Long Wait" to "a-book:spell/long-wait", // a number past any count
            "Half Step" to "a-book:spell/half-step", // a level between two
            "Bad Class" to "a-book:spell/bad-class", // a class named by no id
            "Numbered Name" to "a-book:spell/numbered-name", // a name that is a number
            "Shy Rite" to "a-book:spell/shy-rite", // a flag written as a word
        )
        val expected = refused.map { (_, id) -> written(id) }

        // When
        val actual = refused.map { (name) -> jsonText(printings.spell(name) ?: Value.Null) }

        // Then
        assertEquals(expected, actual)
    }

    // The schema's patterns end at the end of the text, as the schema library reads them: an id with a line break after
    // it is no id, so the printing is refused and kept as its file writes it.
    @Test
    fun `a class id with a line break after it is refused as the schema's pattern refuses it`() {
        // Given
        val printing = content.first { it["id"] == Value.Text("b-book:spell/ash-lance") }
        val broken = Value.Mapping(printing.entries.map { (key, value) -> key to if (key == "classes") Value.Sequence(listOf(Value.Text("a-book:class/ember-adept\n"))) else value })
        val lookup = RulesSpells(listOf(checkNotNull(ContentId.parse("b-book:spell/ash-lance")))) { yamlOf(broken) }
        val expected = jsonText(broken)

        // When
        val actual = jsonText(lookup.spell("Ash Lance") ?: Value.Null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `whether a resolution does something is the rules' answer`() {
        // Given
        val calls = recorded("doesSomething")
        val expected = calls.map { it["out"] }

        // When
        val actual = calls.map { Value.Flag(printings.doesSomething(it["resolution"] as Value.Mapping)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an activation a higher slot makes is the rules' scaling`() {
        // Given
        val calls = recorded("scaleActivation")
        val expected = calls.map { jsonText(it["out"] ?: Value.Null) }

        // When
        val actual = calls.map {
            jsonText(printings.scaleActivation(it["activation"] as Value.Mapping, it["step"] as Value.Mapping, (it["times"] as Value.Number).number))
        }

        // Then
        assertEquals(expected, actual)
    }
}
