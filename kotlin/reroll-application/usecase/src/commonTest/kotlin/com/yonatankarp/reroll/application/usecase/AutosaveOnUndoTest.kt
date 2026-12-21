package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Autosaves
import com.yonatankarp.reroll.application.fixtures.aDayAtTheLists
import com.yonatankarp.reroll.application.fixtures.swearing
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.play.Undone
import kotlin.test.Test
import kotlin.test.assertEquals

// The game keeps a run under its autosave as an answer is taken back, as after an answer, where it keeps one.
class AutosaveOnUndoTest {
    private val sworn = aDayAtTheLists("strict").swearing("fealty")

    @Test
    fun `an answer taken back keeps the run as it stood before and tells it was kept`() {
        // Given
        val autosaves = Autosaves()
        val expected: Pair<Undone, List<Session>> = Undone.Back(sworn, Saved.Kept) to listOf(sworn)

        // When
        val actual = UndoAnswerService(autosaves)(sworn.swearing("lion")) to autosaves.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer taken back whose autosave is not kept tells why`() {
        // Given
        val refused = Saved.NotKept("The disk is full")
        val expected = Undone.Back(sworn, refused)

        // When
        val actual = UndoAnswerService(Autosaves(refused))(sworn.swearing("lion"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer that stands keeps nothing`() {
        // Given
        val autosaves = Autosaves()
        val expected: Pair<Undone, List<Session>> = Undone.Refused(Undone.Reason.NotAllowed) to emptyList()

        // When
        val actual = UndoAnswerService(autosaves)(sworn) to autosaves.kept

        // Then
        assertEquals(expected, actual)
    }
}
