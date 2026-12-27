package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// Which black-box cases each pack keeps, and what each is recorded as, is the corpus's to say: the d6 cases and the
// D&D cases alike.
class CorpusListedTest {
    private val packs = listOf("d6", "dnd")

    @Test
    fun `each packs cases kept are those the corpus lists`() {
        // Given
        val expected = packs.map { pack ->
            pack to corpus.filter { it.pack == pack }.map { it.adventure to it.name }.sortedBy { it.toString() }
        }

        // When
        val actual = packs.map { pack -> pack to keptCases(pack).sortedBy { it.toString() } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every case of each pack is recorded under the runners contract as what the corpus lists it as`() {
        // Given
        val listed = packs.map { pack -> pack to corpus.filter { it.pack == pack } }
        val expected = listed.map { (pack, cases) -> pack to cases.toList() }

        // When
        val actual = listed.map { (pack, cases) -> pack to cases.map { Case.of(it.pack, it.adventure, it.name).listed } }

        // Then
        assertEquals(expected, actual)
    }
}
