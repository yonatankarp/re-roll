package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.enterScene
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.luck
import com.yonatankarp.reroll.run.fixtures.onTheFerry
import com.yonatankarp.reroll.run.fixtures.round
import kotlin.test.Test
import kotlin.test.assertEquals

class GameStateTest {
    // Two rounds against a rat wait one on the other, so a stack kept each once, or the other way round, is seen.
    @Test
    fun `a run keeps what it waits on when the callers list changes`() {
        // Given
        val given = mutableListOf(enterScene("ferry"), round("rats", "rat"), round("rats", "rat"), enterScene("shore"))
        val run = aRunOnTheFerry(stack = given)
        val expected = listOf(enterScene("ferry"), round("rats", "rat"), round("rats", "rat"), enterScene("shore"))

        // When
        given.reverse()
        given.removeLast()
        val actual = run.stack

        // Then
        assertEquals(expected, actual)
    }

    // Each row changes one part of the run on the ferry alone.
    @Test
    fun `a run differs from one that stands anywhere else`() {
        // Given
        val onTheFerry = aRunOnTheFerry()
        val others = mapOf(
            "the play dice stopped elsewhere" to aRunOnTheFerry(dice = RngState.fromSeed("shore:play")),
            "the rats waiting under the ferry" to
                aRunOnTheFerry(stack = listOf(round("rats", "rat", "rat"), enterScene("ferry"))),
            "the ferry visited once more" to aRunOnTheFerry(story = onTheFerry().apply(entered("ferry"))),
            "the player luckier" to aRunOnTheFerry(system = luck("player" to 2)),
        )
        val expected = others.mapValues { false }

        // When
        val actual = others.mapValues { (_, other) -> other == onTheFerry }

        // Then
        assertEquals(expected, actual)
    }
}
