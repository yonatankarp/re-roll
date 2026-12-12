package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.LIGHTHOUSE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Step
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionRefusedTest {
    private val Answered.refusal: Step.Refused?
        get() = when (this) {
            is Answered.Refused -> reason
            is Answered.Next -> null
        }

    @Test
    fun `an option the shore does not offer is refused as not offered`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-0")
        val expected = Step.Refused.NotOffered(Option.Id("nope"))

        // When
        val actual = AnswerDecisionService(autosave = null)(session, Option.Id("nope")).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an option not offered is refused in the words the player is told`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-0").answering("0")
        val expected = "Unknown option \"2\""

        // When
        val actual = AnswerDecisionService(autosave = null)(session, Option.Id("2")).refusal?.said

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer once the adventure has ended is refused as nothing waits`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-0").answering("1")
        val expected = Step.Refused.NothingWaiting

        // When
        val actual = AnswerDecisionService(autosave = null)(session, Option.Id("0")).refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer once the adventure has ended is refused in the words the player is told`() {
        // Given
        val session = aRunOf(LIGHTHOUSE, "bot-1").answering("1")
        val expected = "No decision is waiting"

        // When
        val actual = AnswerDecisionService(autosave = null)(session, Option.Id("0")).refusal?.said

        // Then
        assertEquals(expected, actual)
    }
}
