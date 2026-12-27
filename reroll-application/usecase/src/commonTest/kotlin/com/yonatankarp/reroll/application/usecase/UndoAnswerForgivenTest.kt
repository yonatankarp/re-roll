package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.aDayAtTheLists
import com.yonatankarp.reroll.application.fixtures.swearing
import com.yonatankarp.reroll.application.fixtures.theLists
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import com.yonatankarp.reroll.application.port.input.shown.Line
import kotlin.test.Test
import kotlin.test.assertEquals

// Under lenient mercy any answer can be taken back, even the one that ended the day, one after another back to the
// start; and a day taken up again from its save takes back its last answer as the day played on did.
class UndoAnswerForgivenTest {
    private val lists = theLists()
    private val begun = aDayAtTheLists("lenient", lists)

    private fun Session.undoneOnce(): Session = when (val undone = UndoAnswerService(autosave = null)(this)) {
        is Undone.Back -> undone.session
        is Undone.Refused -> error("Refused: ${undone.reason}")
    }

    private fun Session.takenUpAgain(): Session = when (val loaded = lists.load(saved())) {
        is Loaded.Playing -> loaded.session
        is Loaded.Refused -> error("Refused: ${loaded.findings}")
    }

    @Test
    fun `every answer of a lenient day can be taken back`() {
        // Given
        val expected = listOf(false, true, true, true, true)

        // When
        val actual = listOf(
            begun, begun.swearing("fealty"), begun.swearing("fealty", "lion"), begun.swearing("fealty", "lion", "wit"),
            begun.swearing("fealty", "lion", "wit", "0"),
        ).map { it.undoable }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an oath sworn under lenient mercy is taken back to the start`() {
        // Given
        val expected = Undone.Back(begun)

        // When
        val actual = UndoAnswerService(autosave = null)(begun.swearing("fealty"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `riding home at the end of a lenient day is taken back to the lists`() {
        // Given
        val inTheLists = begun.swearing("fealty", "lion", "wit")
        val expected = Undone.Back(inTheLists)

        // When
        val actual = UndoAnswerService(autosave = null)(inTheLists.swearing("0"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answers taken back one after another walk the day back to its start`() {
        // Given
        val expected = listOf(begun.swearing("fealty", "lion"), begun.swearing("fealty"), begun)

        // When
        val walked = begun.swearing("fealty", "lion", "wit")
        val actual = generateSequence(walked.undoneOnce()) { if (it.undoable) it.undoneOnce() else null }.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a day taken up again from its save takes back its last answer as the day played on did`() {
        // Given
        val expected = begun.swearing("fealty")

        // When
        val actual = begun.swearing("fealty", "lion").takenUpAgain().undoneOnce()

        // Then
        assertEquals(expected, actual)
    }

    // A day taken up again has told nothing, so taking back tells again what the answer before it told.
    @Test
    fun `an answer taken back after a day is taken up again tells again what the answer before it told`() {
        // Given
        val expected = listOf(Line(Line.Kind.Event, "Oath: fealty, 2"))

        // When
        val actual = begun.swearing("fealty", "lion").takenUpAgain().undoneOnce().lines

        // Then
        assertEquals(expected, actual)
    }

    // Between two steps of making arms an answer can be taken back under any mercy, so too once taken up again.
    @Test
    fun `a strict day taken up again between two steps can take back its last answer`() {
        // Given
        val expected = true

        // When
        val actual = aDayAtTheLists("strict", lists).swearing("fealty", "lion").takenUpAgain().undoable

        // Then
        assertEquals(expected, actual)
    }
}
