package com.yonatankarp.reroll.application.port.input.shown

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LeadTest {
    private val theLedger = Lead.Clue("The ledger lists more hay than the stables hold.", 1)
    private val theCrates = Lead.Clue("Crates hide under the straw.", 3)

    @Test
    fun `a lead keeps its clues as they were whatever becomes of the list given`() {
        // Given
        val clues = mutableListOf(theLedger)
        val lead = Lead(clues)
        val expected = listOf(theLedger)

        // When
        clues += theCrates
        val actual = lead.clues

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lead is refused without a clue`() {
        // Given
        val expected = "A lead is a clue found, at least"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Lead(emptyList()) }.message

        // Then
        assertEquals(expected, actual)
    }
}
