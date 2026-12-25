package com.yonatankarp.reroll.dnd.yaml

import com.yonatankarp.reroll.yaml.plugin.NotPlayedYet
import kotlin.test.Test
import kotlin.test.assertEquals

// A spell whose casting takes longer than a fight leaves, or whose activation is kept for outside one, is cast only
// between fights, and plays only where it does something then.

/** Up to five allies within 30 feet healed 2d8 and the caster's spellcasting ability modifier, cast with a level 1 slot. */
private const val A_PRAYER = "cost: [action, slot], targeting: { creatures: 5, range: 30, side: ally }, " +
    "resolution: { kind: automatic, effects: [{ kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }] }"

/** A level 1 prayer healing as [A_PRAYER] heals, and 1d8 more for each slot level above 1, whose activation adds [mark]. */
private fun aPrayerWith(mark: String = "", spellKeys: String = ""): SpellEntry =
    aSpellWith("${spellKeys}level: 1, duration: instantaneous, upcast: { perSlotLevel: { addDice: 1d8 } }, activation: { $A_PRAYER$mark }")

/** A fire bolt cast at a foe, with a level 1 slot. */
private const val A_BOLT = "cost: [action, slot], $ONE_FOE, $A_SPELL_ATTACK"

class BetweenFightsSpellReadTest {
    @Test
    fun `a heal whose activation is kept for outside a fight is cast only between fights and its mark is not told`() {
        // Given
        val expected = true to emptyList<NotPlayedYet>()

        // When
        val actual = aPrayerWith(", outOfCombat: true").let { it.spell?.onlyBetweenFights to it.notPlayed.drop(1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal too long to cast in a fight is cast only between fights and its casting time is not told`() {
        // Given
        val expected = true to emptyList<NotPlayedYet>()

        // When
        val actual = aPrayerWith(spellKeys = "outOfCombat: castingTime, ").let { it.spell?.onlyBetweenFights to it.notPlayed.drop(1) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a heal with no mark for outside a fight is cast in one too`() {
        // Given
        val expected = false

        // When
        val actual = aPrayerWith().spell?.onlyBetweenFights

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell cast only between fights that does nothing then is told and plays no spell`() {
        // Given
        val rows = mapOf(
            "an attack kept for outside a fight" to
                ("level: 1, duration: instantaneous, activation: { $A_BOLT, outOfCombat: true }" to NotPlayedYet("activation.outOfCombat", "outOfCombat")),
            "an attack too long to cast in a fight" to
                ("outOfCombat: castingTime, level: 1, duration: instantaneous, activation: { $A_BOLT }" to NotPlayedYet("outOfCombat", "outOfCombat")),
        )
        val expected = rows.mapValues { (_, row) -> listOf(row.second) to null }

        // When
        val actual = rows.eachRead { row -> aSpellWith(row.first).let { it.notPlayed.drop(1) to it.spell } }

        // Then
        assertRows(expected, actual)
    }

    @Test
    fun `an activation kept for a scenes checks is told and plays no spell, its upcast told with it`() {
        // Given
        val expected = listOf(NotPlayedYet("activation.outOfCombat", "outOfCombat"), NotPlayedYet("upcast.perSlotLevel", "addDice")) to null

        // When
        val actual = aPrayerWith(", outOfCombat: scene").let { it.notPlayed.drop(1) to it.spell }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell kept for use outside a fight only is told and plays no spell`() {
        // Given
        val expected = true to null

        // When
        val actual = aPrayerWith(spellKeys = "outOfCombat: utility, ").let { it.notPlayed.contains(NotPlayedYet("outOfCombat", "utility")) to it.spell }

        // Then
        assertEquals(expected, actual)
    }
}
