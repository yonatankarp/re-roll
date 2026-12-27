package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.system.REARGUARD_ON_HARD
import com.yonatankarp.reroll.dnd.system.ROADSIDE_ON_NORMAL
import com.yonatankarp.reroll.dnd.system.Replay
import com.yonatankarp.reroll.run.state.Stacked
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight saved before any of its steps, loaded and played on, logs what the fight that never stopped logs, and ends
// where it ends.

/**
 * [replay]'s fight saved before each of its [steps] in turn, loaded and played on: what each logged and where it ended.
 */
private fun savedAtEveryStep(replay: Replay, steps: Int): List<Pair<List<String>, FightPoint>> {
    var before = Played(emptyList(), theStartOf(replay), 0)
    return (0 until steps).map { step ->
        if (step > 0) before = played(before.at, 1).let { Played(before.log + it.log, it.at, step) }
        val after = played(savedAndLoaded(before.at))
        before.log + after.log to after.at
    }
}

class ContinuedFightTest {
    @Test
    fun `the roadside fight on normal saved at any step plays on as the fight never saved`() {
        // Given
        val unbroken = played(theStartOf(ROADSIDE_ON_NORMAL))
        val expected = List(unbroken.steps) { unbroken.log to unbroken.at }

        // When
        val actual = savedAtEveryStep(ROADSIDE_ON_NORMAL, unbroken.steps)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fight on hard saved at any step plays on as the fight never saved`() {
        // Given
        val unbroken = played(theStartOf(REARGUARD_ON_HARD))
        val expected = List(unbroken.steps) { unbroken.log to unbroken.at }

        // When
        val actual = savedAtEveryStep(REARGUARD_ON_HARD, unbroken.steps)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the roadside fight is saved at points where a question waits on its answer`() {
        // Given
        val start = theStartOf(ROADSIDE_ON_NORMAL)
        val steps = played(start).steps
        val expected = true

        // When
        val actual = (0 until steps).any { step -> played(start, step).at.stack.firstOrNull() is Stacked.Waiting }

        // Then
        assertEquals(expected, actual)
    }
}
