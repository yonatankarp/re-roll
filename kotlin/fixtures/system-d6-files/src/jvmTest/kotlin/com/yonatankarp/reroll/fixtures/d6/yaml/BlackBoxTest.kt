package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// The screens a recorded run shows, played again from the d6 packs as they ship, read through d6's own files: each
// answer is the option the recorded command names on the screen before it.
private fun Recorded.played(): List<Screen> {
    val start = shippedTable(adventure).start(Seed(seed), emptyMap())
    return answers.runningFold(start) { session: Session, option ->
        when (val answered = session.answer(Option.Id(option))) {
            is Answered.Next -> answered.session
            is Answered.Refused -> error("The answer $option was refused: ${answered.reason.said}")
        }
    }.map { it.screen }
}

// The black-box cases of the d6 packs that answer by id, by number or by label. Saves, refusals and an act of several
// answers are the black-box runner's.
class BlackBoxTest {
    @Test
    fun `runs of the goblin ambush show the screens recorded from the old game`() {
        // Given
        val cases = listOf("bot-0", "bot-1", "bot-3", "bot-4", "answer-by-id", "answer-by-number", "answer-by-label")
            .map { Recorded.of("goblin-ambush", it) }
        val expected = cases.map { it.screens }

        // When
        val actual = cases.map { it.played() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `runs of the haunted house show the screens recorded from the old game`() {
        // Given
        val cases = listOf("bot-0", "bot-2", "bot-3", "bot-5", "answer-by-label").map { Recorded.of("haunted-house", it) }
        val expected = cases.map { it.screens }

        // When
        val actual = cases.map { it.played() }

        // Then
        assertEquals(expected, actual)
    }
}
