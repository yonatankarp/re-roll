package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.monster.SrdMonsters
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// An encounter in the lair of its one legendary creature is weighed against the stat blocks of what it fields: a goblin
// warrior made up with Legendary Resistance, one made up so that water also harms it, and a plain goblin warrior. Two
// or more legendary creatures that would be fielded mean the lair is no one's; one is the lair's creature.

private val LEGEND = requireNotNull(ContentId.parse("test:monster/lair-legend"))
private val WATER_SHY_LEGEND = requireNotNull(ContentId.parse("test:monster/water-shy-legend"))
private val NO_STAT_BLOCK = requireNotNull(ContentId.parse("test:monster/nowhere"))

private fun aLegend(waterSusceptible: Boolean): Monster {
    val goblin = SrdMonsters.goblinWarrior
    return Monster(
        15, 10, abilityScores(8, 15, 10, 10, 8, 8), 2, 1, goblin.actions, null,
        initiative = 2, speed = 30, damageResponse = goblin.damageResponse, advantageDamage = null, bonusTactics = emptySet(),
        creatureType = goblin.creatureType, waterSusceptible = waterSusceptible,
        legendaryResistance = Monster.LegendaryResistance(1, 2),
    )
}

private val STAT_BLOCKS: Map<ContentId, Monster> = mapOf(
    LEGEND to aLegend(waterSusceptible = false),
    WATER_SHY_LEGEND to aLegend(waterSusceptible = true),
    GOBLIN_WARRIOR to SrdMonsters.goblinWarrior,
)

/** Whether the encounter fielding [fielded] in the lair [lair] says, underwater where [underwater], is no one's lair. */
private fun noOnesLair(lair: DndEncounter.Lair?, vararg fielded: DndEncounter.Fielded, underwater: Boolean = false): Boolean {
    val encounter = when (val built = DndEncounter.of(Encounter.Id("den"), fielded.toList(), null, null, underwater = underwater, lair = lair)) {
        is DndEncounter.Result.Built -> built.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${built.findings}")
    }
    return encounter.lairOfMoreThanOneLegend(STAT_BLOCKS::get)
}

class LairOfMoreThanOneLegendTest {
    @Test
    fun `a lair of its legend that fields two of one legend on one line is no one's`() {
        // Given
        val expected = true

        // When
        val actual = noOnesLair(DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(LEGEND, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair of its legend that fields one legend beside goblin warriors is the legend's`() {
        // Given
        val expected = false

        // When
        val actual = noOnesLair(DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(GOBLIN_WARRIOR, 3), DndEncounter.Fielded(LEGEND, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lair named by its monster that fields two legends is that monster's`() {
        // Given
        val expected = false

        // When
        val actual = noOnesLair(DndEncounter.Lair.Of(LEGEND), DndEncounter.Fielded(LEGEND, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two legends fought in no lair are not weighed`() {
        // Given
        val expected = false

        // When
        val actual = noOnesLair(null, DndEncounter.Fielded(LEGEND, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `underwater a legend that water harms is not fielded, so the other legend's lair stands`() {
        // Given
        val expected = false

        // When
        val actual = noOnesLair(
            DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(LEGEND, 1), DndEncounter.Fielded(WATER_SHY_LEGEND, 1), underwater = true,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of the water a legend that water harms is fielded beside the other`() {
        // Given
        val expected = true

        // When
        val actual = noOnesLair(DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(LEGEND, 1), DndEncounter.Fielded(WATER_SHY_LEGEND, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster with no stat block counts as no legend`() {
        // Given
        val expected = false

        // When
        val actual = noOnesLair(DndEncounter.Lair.OfItsLegend, DndEncounter.Fielded(LEGEND, 1), DndEncounter.Fielded(NO_STAT_BLOCK, 2))

        // Then
        assertEquals(expected, actual)
    }
}
