package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIOR = "{ monster: 'srd52:monster/goblin-warrior' }"

// An encounter fields its monsters by id, 1 of each unless written, on a map if it has one, with loot if it has any.
class EncountersTest {
    @Test
    fun `an encounter fields one of a monster unless a count is written, with no map and no loot`() {
        // Given
        val expected = listOf(EncounterSeen(Encounter.Id("e"), listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 1)), null, null))

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR] }").parts().encounters.map { it.seen() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounters loot holds no items unless written, and an encounter out of a lair plays`() {
        // Given
        val fielded = listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 2))
        val expected = listOf(EncounterSeen(Encounter.Id("e"), fielded, DndEncounter.Loot(Coins.of(500), emptyList()), null))

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ monster: 'srd52:monster/goblin-warrior', count: 2 }], loot: { gold: 5 }, lair: false }",
        ).parts().encounters.map { it.seen() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter has an id and one monster or more`() {
        // Given
        val expected = listOf(
            "0.id: Too small: expected string to have >=1 characters",
            "0.monsters: Too small: expected array to have >=1 items",
        )

        // When
        val actual = fighting("{ id: '', monsters: [] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter is told each bad key, then its unknown keys`() {
        // Given
        val expected = listOf(
            "0.id: Invalid input: expected string, received undefined",
            "0.monsters.0.count: Too small: expected number to be >=1",
            "0: Unrecognized key: \"zeta\"",
        )

        // When
        val actual = fighting("{ monsters: [{ monster: 'srd52:monster/goblin-warrior', count: 0 }], zeta: 1 }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounters id is more than spaces`() {
        // Given
        val expected = listOf("0.id: must not be blank")

        // When
        val actual = fighting("{ id: '  ', monsters: [$WARRIOR] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounters loot is items by their item ids`() {
        // Given
        val expected = listOf("0.loot.items.0: Invalid input")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], loot: { items: ['srd52:monster/goblin-warrior'] } }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sunlight is written only as true`() {
        // Given
        val expected = listOf("0.sunlight: Invalid input")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: false }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster is fielded on one line only`() {
        // Given
        val expected = listOf("0.monsters: Invalid input")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR, { monster: 'srd52:monster/goblin-warrior', count: 2 }] }").told()

        // Then
        assertEquals(expected, actual)
    }
}
