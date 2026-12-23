package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIORS = "monster: 'srd52:monster/goblin-warrior', count: 2"
private const val BOSS = "monster: 'srd52:monster/goblin-boss'"
private val GOBLIN_BOSS = requireNotNull(ContentId.parse("srd52:monster/goblin-boss"))

// A line arrives in a round, or once a creature of a monster another line fields is Bloodied, written one way only.
class EncounterArrivalsTest {
    @Test
    fun `a line reads arriving once a creature of a monster on another line is bloodied`() {
        // Given
        val expected = listOf(DndEncounter.Fielded(GOBLIN_BOSS, 1), DndEncounter.Fielded(GOBLIN_WARRIOR, 2, arrives = Arrives.Bloodied(GOBLIN_BOSS)))

        // When
        val actual = fighting("{ id: e, monsters: [{ $BOSS }, { $WARRIORS, arrives: { bloodied: 'srd52:monster/goblin-boss' } }] }")
            .parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival is written with a round or a monster bloodied, not both and not neither`() {
        // Given
        val expected = listOf(
            "0.monsters.0.arrives: not written in any way allowed here",
            "0.monsters.1.arrives: not written in any way allowed here",
        )

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $WARRIORS, arrives: { round: 2, bloodied: 'srd52:monster/goblin-boss' } }, { $BOSS, arrives: {} }] }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival later, in no round written, is refused`() {
        // Given
        val expected = listOf("0.monsters.1.arrives: expected a map, found text")

        // When
        val actual = fighting("{ id: e, monsters: [{ $BOSS }, { $WARRIORS, arrives: later }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival on the bloodying of a monster no other line fields is refused`() {
        // Given
        val expected = listOf("0.monsters: not written in any way allowed here")

        // When
        val actual = fighting(
            "{ id: e, monsters: [{ $BOSS }, { $WARRIORS, arrives: { bloodied: 'srd52:monster/goblin-warrior' } }] }",
        ).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line arriving on the bloodying of a monster only on a line left out is told and left out`() {
        // Given
        val expected = listOf(
            "encounters.yaml 0.monsters.0.surrenders: surrenders unnumbered",
            "encounters.yaml 0.monsters.1: an arrival on a monster left out",
        ) to listOf(DndEncounter.Fielded(GOBLIN_WARRIOR, 1))

        // When
        val read = fighting(
            "{ id: e, monsters: [{ $BOSS, surrenders: unnumbered }, " +
                "{ monster: 'srd52:monster/bugbear-warrior', arrives: { bloodied: 'srd52:monster/goblin-boss' } }, " +
                "{ monster: 'srd52:monster/goblin-warrior' }] }",
        )
        val actual = read.toldNotPlayed() to read.parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }
}
