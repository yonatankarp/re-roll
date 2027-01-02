package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The face a Death Saving Throw's d20 showed where it counts as a higher one: never that one itself, nor above it.
class DeathSaveNaturalTest {
    private fun aDeathSaveCountingAs19(natural: Int) = DndEvent.DeathSaveRolled(ActorId.PLAYER, face(19), 19, natural = face(natural))

    @Test
    fun `a die counts as no face it shows, and as none below it`() {
        // Given
        val expected = listOf("A d20 that shows 19 does not count up to 19", "A d20 that shows 20 does not count up to 19")

        // When
        val actual = listOf(19, 20).map { assertFailsWith<IllegalArgumentException> { aDeathSaveCountingAs19(natural = it) }.message }

        // Then
        assertEquals(expected, actual)
    }
}
