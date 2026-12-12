package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.aDayAtTheLists
import com.yonatankarp.reroll.application.fixtures.swearing
import com.yonatankarp.reroll.application.port.input.play.Undone
import kotlin.test.Test
import kotlin.test.assertEquals

// Under strict mercy a knight's answer is taken back only between two steps of making their arms: the oath is sworn
// once and for all, the crest can be gone back over while the motto waits, and the motto that leads out of the steps
// into the lists stands. Under any mercy the start alone has nothing to take back.
class UndoAnswerTest {
    private val sworn = aDayAtTheLists("strict").swearing("fealty")

    @Test
    fun `a day just begun has no answer to take back under any mercy`() {
        // Given
        val days = listOf(aDayAtTheLists("strict"), aDayAtTheLists("lenient"), aDayAtTheLists(null))
        val expected = days.map { Undone.Refused(Undone.Reason.NothingToUndo) }

        // When
        val actual = days.map { UndoAnswerService(autosave = null)(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a day just begun cannot take back an answer under any mercy`() {
        // Given
        val expected = listOf(false, false, false)

        // When
        val actual = listOf(aDayAtTheLists("strict"), aDayAtTheLists("lenient"), aDayAtTheLists(null)).map { it.undoable }

        // Then
        assertEquals(expected, actual)
    }

    // The crest waits now, a step to go back over, but the oath it follows was sworn once and for all.
    @Test
    fun `an oath sworn under strict mercy stands`() {
        // Given
        val expected = Undone.Refused(Undone.Reason.NotAllowed)

        // When
        val actual = UndoAnswerService(autosave = null)(sworn)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crest chosen while the motto waits is taken back to the crest as it was asked`() {
        // Given
        val expected = Undone.Back(sworn)

        // When
        val actual = UndoAnswerService(autosave = null)(sworn.swearing("lion"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the motto that leads into the lists stands under strict mercy`() {
        // Given
        val expected = Undone.Refused(Undone.Reason.NotAllowed)

        // When
        val actual = UndoAnswerService(autosave = null)(sworn.swearing("lion", "wit"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `only the crest chosen between two steps can be taken back under strict mercy`() {
        // Given
        val expected = listOf(false, false, true, false, false)

        // When
        val actual = listOf(
            aDayAtTheLists("strict"),
            sworn,
            sworn.swearing("lion"),
            sworn.swearing("lion", "wit"),
            sworn.swearing("lion", "wit", "0"),
        ).map { it.undoable }

        // Then
        assertEquals(expected, actual)
    }

    // The mercy played is the default, strict, when none is chosen or the choice is no mercy at all.
    @Test
    fun `a day begun choosing no mercy or one there is not plays strict`() {
        // Given
        val expected = listOf(false, true, false, false, true, false)

        // When
        val actual = listOf(null, "Lenient").flatMap { mercy ->
            aDayAtTheLists(mercy).swearing("fealty").let { listOf(it, it.swearing("lion"), it.swearing("lion", "wit")) }
        }.map { it.undoable }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same crest chosen again after it was taken back rolls the same die`() {
        // Given
        val expected = sworn.swearing("lion")

        // When
        val back = when (val undone = UndoAnswerService(autosave = null)(expected)) {
            is Undone.Back -> undone.session
            is Undone.Refused -> error("Refused: ${undone.reason}")
        }
        val actual = back.swearing("lion")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each refusal is told in the game's words`() {
        // Given
        val expected = listOf("There is no choice to undo.", "This difficulty doesn't allow undoing a choice.")

        // When
        val actual = listOf(Undone.Reason.NothingToUndo, Undone.Reason.NotAllowed).map { it.said }

        // Then
        assertEquals(expected, actual)
    }
}
