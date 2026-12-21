package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.FixedSeeds
import com.yonatankarp.reroll.application.fixtures.GOBLIN_AMBUSH
import com.yonatankarp.reroll.application.fixtures.PACE
import com.yonatankarp.reroll.application.fixtures.PARLOUR
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.pace
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.fixtures.theShelf
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.turn.Input
import kotlin.test.Test
import kotlin.test.assertEquals

// Starting a run again: the parlour, played at a swift pace from the seed tea, the next seed coffee; the goblin ambush
// from the seed 1, past its road.
class RestartRunTest {
    private val startRun = StartRunService(theShelf(), FixedSeeds("tea", "coffee"), autosave = null)
    private val swift = mapOf(PACE to pace("swift"))
    private val atTea: Session = startRun(PARLOUR, swift).session

    @Test
    fun `a run started again is of the same adventure`() {
        // Given
        val expected = PARLOUR

        // When
        val actual = RestartRunService(startRun)(atTea).session.adventure

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again starts with the options the run chose`() {
        // Given
        val expected = listOf(Input.Start(swift))

        // When
        val actual = RestartRunService(startRun)(atTea).session.inputs

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again starts from the next seed`() {
        // Given
        val expected = Seed("coffee")

        // When
        val actual = RestartRunService(startRun)(atTea).session.seed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again after its answers starts with the options it began with`() {
        // Given
        val restartRun = RestartRunService(StartRunService(theShelf(), FixedSeeds("bot-1"), autosave = null))
        val expected = listOf(Input.Start(emptyMap()))

        // When
        val actual = restartRun(aRunOf(GOBLIN_AMBUSH, "1").answering("0")).session.inputs

        // Then
        assertEquals(expected, actual)
    }
}
