package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.STABLES
import com.yonatankarp.reroll.application.fixtures.STABLES_AGAIN
import com.yonatankarp.reroll.application.fixtures.THE_BRIDLE
import com.yonatankarp.reroll.application.fixtures.THE_CRATES
import com.yonatankarp.reroll.application.fixtures.THE_EMPTY_STALL
import com.yonatankarp.reroll.application.fixtures.THE_LEDGER
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theStablesAgainShelf
import com.yonatankarp.reroll.application.fixtures.theStablesShelf
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.input.shown.Lead
import kotlin.test.Test
import kotlin.test.assertEquals

// The haunted house from bot-3, where talking to the caretaker finds the first clue of her letter, and the stables,
// where the ledger and the loft's crates are clues of the smuggling and the empty stall one of the missing horse, and
// the stables gone over again, where the ledger is read again and the stablehand and the straw each give two clues.
class SessionLeadsTest {
    private val mortarDust = "Fresh mortar dust on the caretaker's sleeves."

    @Test
    fun `a run started has found no leads`() {
        // Given
        val expected = emptyList<Lead>()

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `talking to the caretaker finds the clue of her letter at the first answer`() {
        // Given
        val expected = listOf(Lead(listOf(Lead.Clue(mortarDust, 1))))

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").answering("1").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `trying the cellar door finds no clue`() {
        // Given
        val expected = emptyList<Lead>()

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").answering("0").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the leads found are kept across a load`() {
        // Given
        val keeping = Keeping()
        SaveRunService(keeping.chest)(keeping.aRunOf(HAUNTED_HOUSE, "bot-3").answering("1"), "kept")
        val expected = listOf(Lead(listOf(Lead.Clue(mortarDust, 1))))

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(HAUNTED_HOUSE, "kept")).session.leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clue of another secret is a lead of its own above the first`() {
        // Given
        val expected = listOf(Lead(listOf(Lead.Clue(THE_EMPTY_STALL, 2))), Lead(listOf(Lead.Clue(THE_LEDGER, 1))))

        // When
        val actual = aRunOf(STABLES, "s1", shelf = theStablesShelf()).answering("0", "0").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second clue of a secret goes first in its lead and takes the lead to the top`() {
        // Given
        val expected = listOf(
            Lead(listOf(Lead.Clue(THE_CRATES, 3), Lead.Clue(THE_LEDGER, 1))),
            Lead(listOf(Lead.Clue(THE_EMPTY_STALL, 2))),
        )

        // When
        val actual = aRunOf(STABLES, "s1", shelf = theStablesShelf()).answering("0", "0", "0").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clue found again is kept again in its lead, the newest first`() {
        // Given
        val expected = listOf(Lead(listOf(Lead.Clue(THE_LEDGER, 2), Lead.Clue(THE_LEDGER, 1))))

        // When
        val actual = theStablesAgain().answering("0", "0").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two clues found in one answer the one found second goes first`() {
        // Given
        val expected = listOf(
            Lead(listOf(Lead.Clue(THE_LEDGER, 4), Lead.Clue(THE_LEDGER, 2), Lead.Clue(THE_LEDGER, 1))),
            Lead(listOf(Lead.Clue(THE_EMPTY_STALL, 4))),
        )

        // When
        val actual = theStablesAgain().answering("0", "0", "1", "0").leads

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two clues found in one answer each go first in their own lead, the second found's lead on top`() {
        // Given
        val expected = listOf(
            Lead(listOf(Lead.Clue(THE_BRIDLE, 5), Lead.Clue(THE_EMPTY_STALL, 4))),
            Lead(listOf(Lead.Clue(THE_CRATES, 5), Lead.Clue(THE_LEDGER, 4), Lead.Clue(THE_LEDGER, 2), Lead.Clue(THE_LEDGER, 1))),
        )

        // When
        val actual = theStablesAgain().answering("0", "0", "1", "0", "0").leads

        // Then
        assertEquals(expected, actual)
    }

    private fun theStablesAgain() = aRunOf(STABLES_AGAIN, "e1", shelf = theStablesAgainShelf())
}
