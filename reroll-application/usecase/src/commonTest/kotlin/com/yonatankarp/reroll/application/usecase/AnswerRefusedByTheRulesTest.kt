package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Autosaves
import com.yonatankarp.reroll.application.fixtures.theSalle
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Step
import kotlin.test.Test
import kotlin.test.assertEquals

// An answer offered that the rules refuse as the run settles, as a damaged save's level answers are, is returned as
// refused in the rules' words, never thrown; it keeps nothing under the autosave and leaves the run as it was.
class AnswerRefusedByTheRulesTest {
    private val refusal = "player's level answers are not the picks it asks in turn"

    private val refusingSalle = theSalle(tactics = false, refusing = Refusal(refusal))

    private fun aRefusingBout(): Session = refusingSalle.start(Seed("salle-1"), emptyMap())

    @Test
    fun `an answer the rules refuse is returned in their words, the run and its autosave as they were`() {
        // Given
        val bout = aRefusingBout()
        val autosaves = Autosaves()
        val expected = Triple<Any, List<Session>, Session>(Step.Refused.Unplayable(refusal), emptyList(), aRefusingBout())

        // When
        val answered = AnswerDecisionService(autosaves)(bout, Option.Id("high"))
        val actual = Triple(
            when (answered) {
                is Answered.Refused -> answered.reason
                is Answered.Next -> answered.session
            },
            autosaves.kept,
            bout,
        )

        // Then
        assertEquals(expected, actual)
    }
}
