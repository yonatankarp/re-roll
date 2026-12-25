package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

private const val WARRIORS = "monster: 'srd52:monster/goblin-warrior', count: 2"
private const val BOSS = "monster: 'srd52:monster/goblin-boss'"
private val GOBLIN_BOSS = requireNotNull(ContentId.parse("srd52:monster/goblin-boss"))

// A line written to surrender at no point the rules can read is told as a surrender and left out of the fight.
class SurrendersUnnumberedTest {
    @Test
    fun `a line that surrenders unnumbered is told under surrenders and left out of the fight`() {
        // Given
        val expected = listOf("encounters.yaml 0.monsters.1.surrenders: surrenders unnumbered") to
            listOf(DndEncounter.Fielded(GOBLIN_BOSS, 1))

        // When
        val read = fighting("{ id: e, monsters: [{ $BOSS }, { $WARRIORS, surrenders: unnumbered }] }")
        val actual = read.toldNotPlayed() to read.parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter whose only line surrenders unnumbered fields no monster`() {
        // Given
        val expected = listOf("0.monsters: must list at least 1 item")

        // When
        val actual = fighting("{ id: e, monsters: [{ $WARRIORS, surrenders: unnumbered }] }").told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line waiting on the fall of a line that surrenders unnumbered is left out too`() {
        // Given
        val expected = listOf(
            "encounters.yaml 0.monsters.0.surrenders: surrenders unnumbered",
            "encounters.yaml 0.monsters.1: a break on a monster left out",
        ) to listOf(DndEncounter.Fielded(GOBLIN_BOSS, 1))

        // When
        val read = fighting(
            "{ id: e, monsters: [{ $WARRIORS, surrenders: unnumbered }, " +
                "{ monster: 'srd52:monster/bugbear-warrior', flees: { falls: 'srd52:monster/goblin-warrior' } }, { $BOSS }] }",
        )
        val actual = read.toldNotPlayed() to read.parts().encounters.map { it.seen().fielded }.single()

        // Then
        assertEquals(expected, actual)
    }
}
