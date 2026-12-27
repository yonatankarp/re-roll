package com.yonatankarp.reroll.kernel.event

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertNotEquals

class LevelGainedTest {
    // Rule: the story and the log tell who went up a level by the actor's id.
    @Test
    fun `two actors gaining a level are two different tellings`() {
        // Given
        val expected = NarrativeEvent.LevelGained(ActorId("player"))

        // When
        val actual = NarrativeEvent.LevelGained(ActorId("ally"))

        // Then
        assertNotEquals<NarrativeEvent>(expected, actual)
    }

    // Rule: going up a level is not dropping: a party member that gains a level is told apart from one downed.
    @Test
    fun `an actor gaining a level is not the same telling as that actor downed`() {
        // Given
        val expected: NarrativeEvent = NarrativeEvent.ActorDowned(ActorId("player"))

        // When
        val actual: NarrativeEvent = NarrativeEvent.LevelGained(ActorId("player"))

        // Then
        assertNotEquals(expected, actual)
    }
}
