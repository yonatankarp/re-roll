package com.yonatankarp.reroll.importer.world

import com.yonatankarp.reroll.importer.value.Value
import com.yonatankarp.reroll.yaml.library.Entity
import com.yonatankarp.reroll.yaml.library.Heading
import com.yonatankarp.reroll.yaml.library.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals

// World entities drafted from a book's headings, over invented books, as the old importer drafted them.
class DraftWorldTest {
    private fun drafted(name: String): String {
        val case = WorldCases.case(name)
        return WorldCases.json(draftWorld(case.book, case.source, case.verdicts, case.taken, case.more, case.world))
    }

    // A file taken numbered past, a part's text kept and an entity's left out, an npc in its place and faction, an area
    // under its place, a deity in its pantheon with its marks taken off, an area with no place homeless, another book's
    // place drafted again and the book's own left alone.
    @Test
    fun `lore is named from its heading with its parts text and linked to what it sits in`() {
        // Given
        val name = "lore named from its headings, with its parts' text and what it sits in"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lore goes in the world plugin and rulings and a system's kinds in the book's`() {
        // Given
        val name = "lore in the world plugin, rulings and a system's kinds in the book's"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area sits in the place its heading above states beside another entry`() {
        // Given
        val verdicts = listOf(linked("Mill", 2, "bk:faction/millers", "bk:place/mill"), Verdict.Missing(aHeading("Loft", 3), "area"))
        val expected = listOf("bk:area/mill-loft" to "bk:place/mill")

        // When
        val actual = draftWorld("bk", Value.Text("Book"), verdicts, emptySet()).drafts.map { it.entry.id to it.entry.place }

        // Then
        assertEquals(expected, actual)
    }

    // The mill is held already; the mire's own entry is of another kind, so its place is still its own to draft.
    @Test
    fun `a heading told as another book's lore is drafted unless the book's own of that kind is linked beside it`() {
        // Given
        val verdicts = listOf(linked("Mill", 2, "oth:place/mill", "bk:place/mill"), linked("Mire", 2, "oth:place/mire", "bk:faction/mire"))
        val expected = listOf("bk:place/mire")

        // When
        val actual = draftWorld("bk", Value.Text("Book"), verdicts, emptySet()).drafts.map { it.entry.id }

        // Then
        assertEquals(expected, actual)
    }

    private fun aHeading(text: String, level: Int) = Heading("bk/0001-x#$text", "bk", "0001-x.md", level, text, "")

    // A heading linked to the entities of [ids], in order.
    private fun linked(text: String, level: Int, vararg ids: String): Verdict {
        val entities = ids.map { Entity(id = it, plugin = it.substringBefore(':'), kind = it.substringAfter(':').substringBefore('/'), name = text, edition = "new") }
        return Verdict.Linked(aHeading(text, level), entities.first(), entities.drop(1))
    }

    // A kind in brackets, a variant's word, a price and a free one taken off; a kind no system names left out; a
    // bracket that is no price kept.
    @Test
    fun `a text kind's label is left out of its id and name`() {
        // Given
        val name = "a text kind's label left out of its id and name"
        val expected = WorldCases.recorded(name)

        // When
        val actual = drafted(name)

        // Then
        assertEquals(expected, actual)
    }
}
