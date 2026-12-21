package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that leaves a creature it drops to 0 Hit Points Stable, as a phase spider's Bite: a goblin warrior
// made up so, its Scimitar 1d6 + 2 Slashing, on 5,5, hits an ally on 5,4, then a goblin warrior on 5,3 takes its turn.
// The hit draws only its damage die, the Stable drawing none.

private val STABILIZING = testMonster("stabilizing")

private fun aFightWith(ally: Int, statBlock: ContentId = STABILIZING): DndState = anArena(
    aGoblin(GOBLIN_2, statBlock = statBlock) to Square(5, 5),
    anAlly(hp = ally) to Square(5, 4),
    aGoblin() to Square(5, 3),
)

private fun bitten(fight: DndState, vararg faces: Int, critical: Boolean = false) =
    dealtIn(fight, GOBLIN_2, SCIMITAR, ALLY, *faces, critical = critical)

private val STABLE: Occurrence<DndEvent> = Occurrence.Own(DndEvent.Stabilized(ALLY))

class MonsterStabilizeTest {
    @Test
    fun `a hit that drops its target to 0 leaves it Stable after the damage`() {
        // Given
        val expected = Dealt(listOf(damagedBy(ALLY, 6, DamageType.Slashing), downed(ALLY), STABLE), listOf(4))

        // When
        val actual = bitten(aFightWith(ally = 5), 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the target the hit left Stable makes no death saves, its turn passed over`() {
        // Given
        val fight = aFightWith(ally = 5)
        val expected = GOBLIN

        // When
        val actual = fight.after(bitten(fight, 4).events).apply(DndEvent.TurnAdvanced).combat?.current

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that leaves its target standing leaves nothing more`() {
        // Given
        val expected = listOf(damagedBy(ALLY, 6, DamageType.Slashing))

        // When
        val actual = bitten(aFightWith(ally = 7), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a target already at 0 fails its death save and leaves it dying`() {
        // Given
        val expected = listOf(damagedBy(ALLY, 6, DamageType.Slashing, failures = 1))

        // When
        val actual = bitten(aFightWith(ally = 0), 4).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops its target to 0 by as much again as its most kills it and leaves nothing more`() {
        // Given
        val fight = aFightWith(ally = 1)
        val expected = listOf(damagedBy(ALLY, 14, DamageType.Slashing, critical = true, massive = true, failures = 3), defeated(ALLY))

        // When
        val actual = bitten(fight, 6, 6, critical = true).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same hit from a stat block that prints no stabilizing drops its target to 0, dying`() {
        // Given
        val expected = listOf(damagedBy(ALLY, 6, DamageType.Slashing), downed(ALLY))

        // When
        val actual = bitten(aFightWith(ally = 5, statBlock = GOBLIN_WARRIOR), 4).events

        // Then
        assertEquals(expected, actual)
    }
}
