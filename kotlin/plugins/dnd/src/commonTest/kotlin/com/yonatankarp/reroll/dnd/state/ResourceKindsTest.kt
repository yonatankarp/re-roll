package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ResourceKindsTest {
    @Test
    fun `a resource is told apart by the name the content gives it`() {
        // Given: each name, and what it names
        val table = listOf(
            "hitDice" to "Hit Dice",
            "slot:1" to "spell slots of level 1",
            "slot:9" to "spell slots of level 9",
            "slot:0" to "a pool",
            "slot:10" to "a pool",
            "slot:x" to "a pool",
            "srd52:feature/second-wind" to "a pool",
        )
        val expected = table.map { (_, kind) -> kind }

        // When
        val actual = table.map { (name, _) ->
            when (val resource = Actor.Resource.of(name)) {
                Actor.Resource.HitDice -> "Hit Dice"
                is Actor.Resource.SpellSlot -> "spell slots of level ${resource.level}"
                is Actor.Resource.Pool -> "a pool"
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a resource keeps the name it was given`() {
        // Given
        val names = listOf("hitDice", "slot:3", "slot:0", "srd52:feature/second-wind")
        val expected = names

        // When
        val actual = names.map { Actor.Resource.of(it).toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell slot past the ninth level is refused`() {
        // Given
        val expected = "Spell slots are of level 1 to 9, not 10"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { Actor.Resource.SpellSlot(10) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest gives back every Hit Die and spell slot, and keeps a feature's uses spent`() {
        // Given
        val before = spent(HIT_DICE to 2, FIRST_LEVEL_SLOT to 2, resource("slot:3") to 1, SECOND_WIND to 1)
        val expected = spent(SECOND_WIND to 1)

        // When
        val actual = before.afterRest(Rest.Long, emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest gives nothing back`() {
        // Given
        val before = spent(HIT_DICE to 1, FIRST_LEVEL_SLOT to 2, SECOND_WIND to 1)
        val expected = spent(HIT_DICE to 1, FIRST_LEVEL_SLOT to 2, SECOND_WIND to 1)

        // When
        val actual = before.afterRest(Rest.Short, emptyList())

        // Then
        assertEquals(expected, actual)
    }
}
