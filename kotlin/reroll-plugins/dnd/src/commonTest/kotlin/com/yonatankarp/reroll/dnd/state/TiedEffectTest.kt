package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// An effect that lasts only while its creature has another condition from the same source: the condition it gives
// can't be the one it ends with.

private val A_VENOM = ActiveEffect.Source.of("test:venom")

private fun aVenomGiving(condition: Condition, endsWith: Condition) =
    ActiveEffect(A_VENOM, ActorId.PLAYER, ActiveEffect.What.Has(condition), ActiveEffect.Lasts.UntilEnded, endsWith = endsWith)

class TiedEffectTest {
    @Test
    fun `a paralysis may end with the poison it is given with`() {
        // Given
        val expected = Condition.Poisoned

        // When
        val actual = aVenomGiving(Condition.Paralyzed, endsWith = Condition.Poisoned).endsWith

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison can't end with itself`() {
        // Given
        val expected = "A condition does not end with itself"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aVenomGiving(Condition.Poisoned, endsWith = Condition.Poisoned) }.message

        // Then
        assertEquals(expected, actual)
    }
}
