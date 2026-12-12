package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Autosaves
import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Saved
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The game keeps a run under its autosave as each answer is taken, where it keeps one, and tells what came of it.
class AutosaveOnAnswerTest {
    private val begun = aRunOf(LIGHTHOUSE, "bot-0")

    private fun keptAndTold(answered: Answered): Pair<Session, Saved?>? = when (answered) {
        is Answered.Next -> answered.session to answered.autosaved
        is Answered.Refused -> null
    }

    @Test
    fun `an answer taken keeps the run it carries on to and tells it was kept`() {
        // Given
        val autosaves = Autosaves()
        val expected: Triple<Session?, Saved?, List<Session>> = Triple(begun.answering("0"), Saved.Kept, listOf(begun.answering("0")))

        // When
        val answered = keptAndTold(AnswerDecisionService(autosaves)(begun, Option.Id("0")))
        val actual = Triple(answered?.first, answered?.second, autosaves.kept)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer whose autosave is not kept tells why`() {
        // Given
        val expected = Saved.NotKept("The disk is full")

        // When
        val actual = keptAndTold(AnswerDecisionService(Autosaves(expected))(begun, Option.Id("0")))?.second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer where the game keeps no autosave tells none`() {
        // Given
        val expected: Pair<Session, Saved?>? = begun.answering("0") to null

        // When
        val actual = keptAndTold(AnswerDecisionService(autosave = null)(begun, Option.Id("0")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer refused keeps nothing`() {
        // Given
        val autosaves = Autosaves()
        val expected = emptyList<Session>()

        // When
        AnswerDecisionService(autosaves)(begun, Option.Id("9"))
        val actual = autosaves.kept

        // Then
        assertEquals(expected, actual)
    }
}
