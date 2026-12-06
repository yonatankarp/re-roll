package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PartyMemberTest {
    // A rule the Kotlin design adds. startRun in engine/run/turn.ts names the player's character "You" and each
    // companion by a profile whose name the adventure schema has already refused when empty.
    @Test
    fun needsAName() {
        // Given
        val blank = listOf("", " ", "\t\n")
        val expected = blank.associateWith { "A party member needs a name" }

        // When
        val actual = blank.associateWith { name ->
            assertFailsWith<IllegalArgumentException> {
                PartyMember(ActorId("ana"), name, PartyMember.Role.Companion)
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
