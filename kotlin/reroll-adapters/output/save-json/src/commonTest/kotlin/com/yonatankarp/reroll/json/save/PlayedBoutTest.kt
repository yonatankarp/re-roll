// A test plays the sessions it makes on by hand, which only the use cases may in main code.
@file:OptIn(PlaysTheRun::class)

package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.play.PlaysTheRun
import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.json.fixtures.aBout
import com.yonatankarp.reroll.json.fixtures.answered
import com.yonatankarp.reroll.json.fixtures.ringTable
import com.yonatankarp.reroll.story.state.EndReason
import kotlin.test.Test
import kotlin.test.assertEquals

// Bouts played and saved at each point, read back and taken up at the ring's table: what a save holds is what the run
// stood at, so it plays on as the run that never stopped.
class PlayedBoutTest {
    private fun Session.loaded(): Session = when (val loaded = ringTable.load(saved())) {
        is Loaded.Playing -> loaded.session
        is Loaded.Refused -> error("Refused: ${loaded.findings}")
    }

    @Test
    fun `a bout saved at each point of its runs is saved again as the same text once taken up`() {
        // Given
        val points = listOf(
            aBout("start"), aBout("bell", "0"), aBout("won", "0", "fight"), aBout("fled", "0", "flee"),
            aBout("lost", "0", "yield"), aBout("street", "1"),
        )
        val expected = points.map { it.saved() }

        // When
        val actual = points.map { it.loaded().saved() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bout saved while the bell waits plays on after it is taken up as the run that never stopped`() {
        // Given
        val moves = listOf("fight", "flee", "yield")
        val waiting = aBout("bell", "0")
        val expected = moves.map { waiting.answered(it) }

        // When
        val actual = moves.map { waiting.loaded().answered(it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bout saved at the gate plays on after it is taken up as the run that never stopped`() {
        // Given
        val atTheGate = aBout("gate")
        val expected = listOf(atTheGate.answered("0").answered("fight"), atTheGate.answered("1"))

        // When
        val taken = atTheGate.loaded()
        val actual = listOf(taken.answered("0").answered("fight"), taken.answered("1"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bout saved after the party was defeated is taken up ended in defeat waiting on nothing`() {
        // Given
        val expected = EndReason.Defeat to null

        // When
        val actual = aBout("lost", "0", "yield").loaded().let { it.ended to it.pending }

        // Then
        assertEquals(expected, actual)
    }
}
