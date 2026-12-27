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
            "0.id: must be at least 1 character long",
            "0.monsters: must list at least 1 item",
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
            "0.id: missing, expected text",
            "0.monsters.0.count: must be at least 1",
            "0: unknown key \"zeta\"",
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
        val expected = listOf("0.loot.items.0: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], loot: { items: ['srd52:monster/goblin-warrior'] } }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter written with no sunlight is fought under no sky`() {
        // Given
        val expected = listOf(false)

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR] }").parts().encounters.map { it.sunlight }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sunlight is written only as true`() {
        // Given
        val expected = listOf("0.sunlight: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], sunlight: false }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter written underwater is fought wholly underwater and one written without it is not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], underwater: true }", "{ id: f, monsters: [$WARRIOR] }").parts()
            .encounters.map { it.underwater }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater is written only as true`() {
        // Given
        val expected = listOf("0.underwater: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR], underwater: false }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster is fielded on one line only`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = fighting("{ id: e, monsters: [$WARRIOR, { monster: 'srd52:monster/goblin-warrior', count: 2 }] }").told()

        // Then
        assertEquals(expected, actual)
    }
}
