package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A member of the party set apart and brought back, as a story writes it: the member `who` names, the player or a
// companion by the place it joined the party in, one to seven.
class SetApartReadTest {
    @Test
    fun `a companion is set apart by the place it joined the party in`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.SetApart(ActorId("companion-2")))

        // When
        val actual = doing("dnd5.5e:setApart", "{ who: companion-2 }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character rejoins the party`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.Rejoin(ActorId.PLAYER))

        // When
        val actual = doing("dnd5.5e:rejoin", "{ who: player }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the seventh companion, the last a party has room for, is set apart`() {
        // Given
        val expected: List<DndEffect> = listOf(DndEffect.SetApart(ActorId("companion-7")))

        // When
        val actual = doing("dnd5.5e:setApart", "{ who: companion-7 }").parts().effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no eighth companion is set apart, as a party has room for seven`() {
        // Given
        val expected = listOf("dnd5.5e:setApart.who: must be one of $THE_PARTY")

        // When
        val actual = doing("dnd5.5e:setApart", "{ who: companion-8 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rejoin naming no one is told whom it may name`() {
        // Given
        val expected = listOf("dnd5.5e:rejoin.who: must be one of $THE_PARTY")

        // When
        val actual = doing("dnd5.5e:rejoin", "{}").told()

        // Then
        assertEquals(expected, actual)
    }
}

/** Everyone a party may name, as a refusal lists them. */
private const val THE_PARTY = "\"player\", \"companion-1\", \"companion-2\", \"companion-3\", \"companion-4\", " +
    "\"companion-5\", \"companion-6\", \"companion-7\""
