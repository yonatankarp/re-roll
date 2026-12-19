package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.ShowsNothing
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theAmbush
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.Opened
import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from bot-4, counted by the chronicle's tally for d6: the hero spends luck it lacks, so the goblin
// and the chief fall while it is unlucky.
class SessionTallyTest {
    @Test
    fun `a run started has nothing to count`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run counts what the system said since it began in the systems words read against the state before each`() {
        // Given
        val expected = listOf("2 fell to an unlucky hero")

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck", "0").tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run keeps counting from its start as it goes on past what it counted`() {
        // Given
        val fought = aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        val expected = fought.tally

        // When
        val actual = fought.answering("0").tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run taken up again from its save counts from its start again`() {
        // Given
        val keeping = Keeping()
        val fought = keeping.aRunOf(GOBLIN_AMBUSH, "bot-4").answering("0", "takeTime", "spendLuck")
        SaveRunService(keeping.chest)(fought, "kept")
        val expected = fought.tally

        // When
        val actual = LoadRunService(keeping.shelf, keeping.chest)(SaveName(GOBLIN_AMBUSH, "kept")).session.tally

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a system that counts no moments tallies nothing however many foes fall`() {
        // Given
        val silent = Shelf(GOBLIN_AMBUSH to Opened.Ready(theAmbush(view = ShowsNothing())))
        val expected = emptyList<String>()

        // When
        val actual = aRunOf(GOBLIN_AMBUSH, "bot-4", shelf = silent).answering("0", "takeTime", "spendLuck", "0").tally

        // Then
        assertEquals(expected, actual)
    }
}
