package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What damage leaves of a creature's Death Saving Throws, as the rules log it with the damage: only a change is
// logged. The fighter, standing at 12 or dying at 0.

class DeathSavesHurtTest {
    @Test
    fun `a hit on a standing fighter logs no death saves`() {
        // Given
        val standing = fighter(ActorId.PLAYER)

        // When
        val actual = standing.deathSavesHurt(5, critical = true, massive = false)

        // Then
        assertEquals(null, actual)
    }

    @Test
    fun `a hit on a dying fighter logs the failure it leaves`() {
        // Given
        val dying = fighter(ActorId.PLAYER, hp = 0, failures = 1)
        val expected = Actor.DeathSaves(0, 2)

        // When
        val actual = dying.deathSavesHurt(5, critical = false, massive = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit a dying fighter's temporary hit points take in full logs no death saves`() {
        // Given
        val dying = fighter(ActorId.PLAYER, hp = 0, failures = 1).copy(tempHp = 5)

        // When
        val actual = dying.deathSavesHurt(5, critical = false, massive = false)

        // Then
        assertEquals(null, actual)
    }
}
