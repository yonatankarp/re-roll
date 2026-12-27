package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.LINES
import com.yonatankarp.reroll.application.fixtures.theSalle
import com.yonatankarp.reroll.application.port.input.play.Answered
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

// A rule system's tactics suggest an answer to its own decision, drawn on the asker's dice; one without tactics suggests
// nothing, and a scene's choice is never theirs. Asking leaves the run as it was: answering after a suggestion plays as
// answering without one. Tactics the rules refuse to weigh, as only a damaged save asks, suggest nothing; any other
// fault of theirs escapes.
class SuggestAnswerTest {
    private fun aBout(tactics: Boolean): Session = theSalle(tactics).start(Seed("salle-1"), emptyMap())

    private fun theBotsDice(seed: String) = SeededDice(RngState.fromSeed(seed))

    private fun Session.answered(option: Option.Id): Session = when (val answered = answer(option)) {
        is Answered.Next -> answered.session
        is Answered.Refused -> error("Refused: ${answered.reason}")
    }

    @Test
    fun `a system with tactics suggests the line its tactics draw on the askers dice`() {
        // Given
        val bout = aBout(tactics = true)
        val seeds = listOf("bot-0:bot", "bot-1:bot", "bot-2:bot", "bot-3:bot")
        val expected = seeds.map { LINES[theBotsDice(it).below(LINES.size)].id }

        // When
        val actual = seeds.map { SuggestAnswerService(bout, theBotsDice(it)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a system without tactics suggests nothing`() {
        // Given
        val bout = aBout(tactics = false)

        // When
        val actual = SuggestAnswerService(bout, theBotsDice("bot-0:bot"))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a scenes choice is never the tactics to suggest`() {
        // Given
        val bout = aBout(tactics = true)
        val inTheSalle = bout.answered(LINES.first().id)

        // When
        val actual = SuggestAnswerService(inTheSalle, theBotsDice("bot-0:bot"))

        // Then
        assertNull(actual)
    }

    @Test
    fun `answering after a suggestion plays the run as answering without one`() {
        // Given
        val line = LINES.last().id
        val salle = theSalle(tactics = true)
        val expected = salle.start(Seed("salle-1"), emptyMap()).answered(line)
        val bout = salle.start(Seed("salle-1"), emptyMap())

        // When
        SuggestAnswerService(bout, theBotsDice("bot-0:bot"))
        val actual = bout.answered(line)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a suggestion leaves the session it was asked of as it was`() {
        // Given
        val salle = theSalle(tactics = true)
        val expected = salle.start(Seed("salle-1"), emptyMap())
        val bout = salle.start(Seed("salle-1"), emptyMap())

        // When
        SuggestAnswerService(bout, theBotsDice("bot-0:bot"))
        val actual = bout

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `tactics the rules refuse to weigh suggest nothing`() {
        // Given
        val bout = theSalle(tactics = true, faulting = Refusal("player knows no spell srd52:spell/wish")).start(Seed("salle-1"), emptyMap())

        // When
        val actual = SuggestAnswerService(bout, theBotsDice("bot-0:bot"))

        // Then
        assertNull(actual)
    }

    @Test
    fun `a fault in the tactics escapes the suggestion`() {
        // Given
        val bout = theSalle(tactics = true, faulting = IllegalStateException("a fault")).start(Seed("salle-1"), emptyMap())

        // When
        val actual = assertFailsWith<IllegalStateException> { SuggestAnswerService(bout, theBotsDice("bot-0:bot")) }.message

        // Then
        assertEquals("a fault", actual)
    }

    @Test
    fun `a failed requirement in the tactics, no refusal of the rules, escapes the suggestion`() {
        // Given
        val bout = theSalle(tactics = true, faulting = IllegalArgumentException("a requirement")).start(Seed("salle-1"), emptyMap())

        // When
        val actual = assertFailsWith<IllegalArgumentException> { SuggestAnswerService(bout, theBotsDice("bot-0:bot")) }.message

        // Then
        assertEquals("a requirement", actual)
    }
}
