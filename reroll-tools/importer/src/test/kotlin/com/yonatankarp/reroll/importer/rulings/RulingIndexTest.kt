package com.yonatankarp.reroll.importer.rulings

import com.yonatankarp.reroll.application.port.input.library.RulingRef
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals

// The index of rulings beside the sections they rule on, written as each ruling book's rulings.json.
class RulingIndexTest {
    @Test
    fun `a ruling is listed beside each section that describes what it rules on`() {
        // Given
        val shelf = RulingCases.shelf("a ruling beside the section of what it rules on")
        val expected = RulingCases.files("a ruling beside the section of what it rules on")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ruling is listed beside a section for whichever of its entities, or their copies, it rules on`() {
        // Given
        val heading = Heading("hb/0003-wards#wards", "hb", "0003-wards.md", 2, "Wards", "")
        val entities = listOf("hb:rule-term/ward", "srd:rule-term/veil").map { Entity(id = it, plugin = "hb", kind = "rule-term", name = it, edition = "new") }
        val questions = listOf("Ward?" to "hb:rule-term/ward", "Veil?" to "hb:rule-term/veil")
        val asked = questions.map { (text, _) -> Verdict.Missing(Heading("sa/0001-q#$text", "sa", "0001-q.md", 3, text, ""), "ruling") }
        val rulings = questions.map { (text, about) -> Ruling("sa", listOf("sa/0001-q#$text"), listOf(about)) }
        val expected = mapOf("sa" to mapOf("hb/0003-wards.md" to listOf(RulingRef("sa", "0001-q.md", "Ward?"), RulingRef("sa", "0001-q.md", "Veil?"))))

        // When
        val actual = rulingIndex(rulings, asked + Verdict.Linked(heading, entities.first(), entities.drop(1))) { id ->
            listOf("hb:rule-term/veil").filter { id == "srd:rule-term/veil" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section linked to a copy lists nothing when no copies are given`() {
        // Given
        val shelf = RulingCases.shelf("a section linked to a copy, with no copies given")
        val expected = RulingCases.files("a section linked to a copy, with no copies given")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a section linked to a copy of what a ruling rules on lists it`() {
        // Given
        val shelf = RulingCases.shelf("a section linked to a copy")
        val expected = RulingCases.files("a section linked to a copy")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `rulings are listed in reading order, each section once, sections in order, never beside a ruling book's own`() {
        // Given
        val shelf = RulingCases.shelf("rulings in reading order and sections in order")
        val expected = RulingCases.files("rulings in reading order and sections in order")

        // When
        val actual = RulingCases.written(rulingIndex(shelf.rulings, shelf.verdicts, shelf.same))

        // Then
        assertEquals(expected, actual)
    }
}
