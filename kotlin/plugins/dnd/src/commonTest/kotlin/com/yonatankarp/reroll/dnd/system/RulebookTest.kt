package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Pregen
import kotlin.test.Test
import kotlin.test.assertEquals

private fun findingsOf(vararg pregens: Pregen): List<Rulebook.Finding> =
    when (val result = Rulebook.of(pregens.toList())) {
        is Rulebook.Result.Built -> emptyList()
        is Rulebook.Result.Refused -> result.findings
    }

/** The fighter's build under the rogue's id, as content that gives one id twice would. */
private val ANOTHER_ROGUE = pregen("rogue", "Another Rogue", SRD_FIGHTER.build)

class RulebookTest {
    @Test
    fun `a rulebook keeps its pregens in the order given`() {
        // Given
        val expected = listOf(SRD_WIZARD, SRD_ROGUE, SRD_CLERIC)

        // When
        val actual = rulebookOf(SRD_WIZARD, SRD_ROGUE, SRD_CLERIC).pregens

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rulebook keeps its own copy of the pregens`() {
        // Given
        val given = mutableListOf(SRD_FIGHTER)
        val rulebook = when (val result = Rulebook.of(given)) {
            is Rulebook.Result.Built -> result.rulebook
            is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
        }
        val expected = listOf(SRD_FIGHTER)

        // When
        given += SRD_ROGUE
        val actual = rulebook.pregens

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content with no pregen is refused`() {
        // Given
        val expected = listOf(Rulebook.Finding.NoPregen)

        // When
        val actual = findingsOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two pregens under one id are refused once for that id`() {
        // Given
        val expected = listOf(Rulebook.Finding.PregenTwice(pregenId("rogue")))

        // When
        val actual = findingsOf(SRD_ROGUE, SRD_FIGHTER, ANOTHER_ROGUE, SRD_ROGUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each id given twice is refused, in the order first given`() {
        // Given
        val anotherFighter = pregen("fighter", "Another Fighter", SRD_ROGUE.build)
        val expected =
            listOf(Rulebook.Finding.PregenTwice(pregenId("fighter")), Rulebook.Finding.PregenTwice(pregenId("rogue")))

        // When
        val actual = findingsOf(SRD_FIGHTER, SRD_ROGUE, anotherFighter, ANOTHER_ROGUE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pregens all under their own ids make a rulebook`() {
        // Given
        val expected = emptyList<Rulebook.Finding>()

        // When
        val actual = findingsOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD)

        // Then
        assertEquals(expected, actual)
    }
}
