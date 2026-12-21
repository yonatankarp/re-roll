package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.dnd.treasure.Coins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

private val GOBLIN = requireNotNull(ContentId.parse("srd52:monster/goblin-warrior"))
private val CHIEF = requireNotNull(ContentId.parse("goblin-ambush:monster/chief"))
private val AMBUSH_GOBLIN = requireNotNull(ContentId.parse("goblin-ambush:monster/goblin-warrior"))
private val ROADSIDE = Encounter.Id("roadside")

/** The road with the party's start at 2,4 and the monsters' starts at 9,4, 9,6 and 10,5. */
private val ROAD_MAP = battlemapOf(ROAD, listOf(Square(2, 4)), listOf(Square(9, 4), Square(9, 6), Square(10, 5)))

private fun findingsOf(fielded: List<DndEncounter.Fielded>, withMap: Boolean = true) =
    when (val result = DndEncounter.of(ROADSIDE, fielded, ROAD_MAP.takeIf { withMap }, null)) {
        is DndEncounter.Result.Built -> emptyList()
        is DndEncounter.Result.Refused -> result.findings
    }

class DndEncounterTest {
    @Test
    fun `an encounter fielding as many monsters as its map has starts is fought`() {
        // Given
        val expected = emptyList<DndEncounter.Finding>()

        // When
        val actual = findingsOf(listOf(DndEncounter.Fielded(GOBLIN, 2), DndEncounter.Fielded(CHIEF, 1)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding more monsters than its map has starts is refused`() {
        // Given
        val expected = listOf(DndEncounter.Finding.TooFewStarts(starts = 3, monsters = 4))

        // When
        val actual = findingsOf(listOf(DndEncounter.Fielded(GOBLIN, 3), DndEncounter.Fielded(CHIEF, 1)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter with no map fields any number of monsters`() {
        // Given
        val expected = emptyList<DndEncounter.Finding>()

        // When
        val actual = findingsOf(listOf(DndEncounter.Fielded(GOBLIN, 9)), withMap = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding no monster is refused`() {
        // Given
        val expected = listOf(DndEncounter.Finding.NoMonsters)

        // When
        val actual = findingsOf(emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding one monster on two lines is refused`() {
        // Given
        val expected = listOf(DndEncounter.Finding.NameFieldedTwice("goblin-warrior"))

        // When
        val actual = findingsOf(listOf(DndEncounter.Fielded(GOBLIN, 1), DndEncounter.Fielded(GOBLIN, 2)), withMap = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter fielding two plugins' monsters of one name is refused`() {
        // Given
        val expected = listOf(DndEncounter.Finding.NameFieldedTwice("goblin-warrior"))

        // When
        val actual = findingsOf(
            listOf(DndEncounter.Fielded(CHIEF, 1), DndEncounter.Fielded(GOBLIN, 1), DndEncounter.Fielded(AMBUSH_GOBLIN, 1)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each name fielded twice is found once, in the order first fielded, before too few starts`() {
        // Given
        val fielded = listOf(GOBLIN, CHIEF, GOBLIN, CHIEF, GOBLIN).map { DndEncounter.Fielded(it, 1) }
        val expected = listOf(
            DndEncounter.Finding.NameFieldedTwice("goblin-warrior"),
            DndEncounter.Finding.NameFieldedTwice("chief"),
            DndEncounter.Finding.TooFewStarts(starts = 3, monsters = 5),
        )

        // When
        val actual = findingsOf(fielded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster is fielded at least once`() {
        // Given
        val expected = "An encounter fields at least 1 of srd52:monster/goblin-warrior, not 0"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEncounter.Fielded(GOBLIN, 0) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter names its monsters in the order fielded`() {
        // Given
        val fielded = listOf(DndEncounter.Fielded(CHIEF, 1), DndEncounter.Fielded(GOBLIN, 2))
        val expected = listOf(CHIEF, GOBLIN)

        // When
        val actual = when (val result = DndEncounter.of(ROADSIDE, fielded, null, null)) {
            is DndEncounter.Result.Built -> result.encounter.references
            is DndEncounter.Result.Refused -> result.findings
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter names its loot's items after its monsters`() {
        // Given
        val potion = requireNotNull(ContentId.parse("srd52:item/potion-of-healing"))
        val loot = DndEncounter.Loot(Coins.of(3000), listOf(potion))
        val expected = listOf(GOBLIN, potion)

        // When
        val fielded = listOf(DndEncounter.Fielded(GOBLIN, 1))
        val actual = when (val result = DndEncounter.of(ROADSIDE, fielded, null, loot)) {
            is DndEncounter.Result.Built -> result.encounter.references
            is DndEncounter.Result.Refused -> result.findings
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot keeps its own copy of its items`() {
        // Given
        val items = mutableListOf(requireNotNull(ContentId.parse("srd52:item/potion-of-healing")))
        val loot = DndEncounter.Loot(Coins.of(3000), items)
        val expected = items.toList()

        // When
        items.clear()
        val actual = loot.items

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `loot apart only in its items is not the same`() {
        // Given
        val potion = requireNotNull(ContentId.parse("srd52:item/potion-of-healing"))
        val expected = DndEncounter.Loot(Coins.of(3000), listOf(potion))

        // When
        val actual = DndEncounter.Loot(Coins.of(3000), emptyList())

        // Then
        assertNotEquals(expected, actual)
    }
}
