package com.yonatankarp.reroll.kernel.event

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertNotEquals

class ActorDownedTest {
    // Rule: the story and the log tell who dropped by the actor's id.
    @Test
    fun `two actors downed are two different tellings`() {
        // Given
        val expected = NarrativeEvent.ActorDowned(ActorId("player"))

        // When
        val actual = NarrativeEvent.ActorDowned(ActorId("ally"))

        // Then
        assertNotEquals<NarrativeEvent>(expected, actual)
    }

    // Rule: dropping to 0 is not death; a downed party member is told apart from a defeated one.
    @Test
    fun `an actor downed is not the same telling as that actor defeated`() {
        // Given
        val expected: NarrativeEvent = NarrativeEvent.ActorDefeated(ActorId("player"))

        // When
        val actual: NarrativeEvent = NarrativeEvent.ActorDowned(ActorId("player"))

        // Then
        assertNotEquals(expected, actual)
    }
}
