package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.aFight
import com.yonatankarp.reroll.dnd.system.fighter
import com.yonatankarp.reroll.dnd.system.goblin
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.system.placed
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

// A creature moving in a fight, as the state keeps it: where it stands and the feet it has moved this turn of its own.

private val PLAYER = ActorId.PLAYER
private val GOBLIN = ActorId("goblin")

private fun DndState.positionOf(actor: ActorId) = combat?.placement?.positions?.get(actor)

private fun DndState.movedBy(actor: ActorId) = combat?.moved(actor)

class MovedTest {
    @Test
    fun `a creature that moves stands where it moved to, having spent the feet`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN))
        val expected = Square(5, 5) to 15

        // When
        val moved = fight.after(DndEvent.Moved(PLAYER, Square(5, 5), 15))
        val actual = moved.positionOf(PLAYER) to moved.movedBy(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second move in the same turn adds to the feet spent`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN))
        val expected = Square(8, 5) to 30

        // When
        val moved = fight.after(DndEvent.Moved(PLAYER, Square(5, 5), 15), DndEvent.Moved(PLAYER, Square(8, 5), 15))
        val actual = moved.positionOf(PLAYER) to moved.movedBy(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a creature's move leaves the others where they stand`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN)).after(DndEvent.Moved(GOBLIN, Square(9, 4), 0))
        val expected = Square(9, 4) to 0

        // When
        val moved = fight.after(DndEvent.Moved(PLAYER, Square(5, 5), 15))
        val actual = moved.positionOf(GOBLIN) to moved.movedBy(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn passing gives the one whose turn it now is all its movement again, and no one else`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN), index = 1)
            .after(DndEvent.Moved(PLAYER, Square(5, 5), 15), DndEvent.Moved(GOBLIN, Square(9, 4), 10))
        val expected = 0 to 10

        // When
        val passed = fight.after(DndEvent.TurnAdvanced)
        val actual = passed.movedBy(PLAYER) to passed.movedBy(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move outside a fight changes nothing`() {
        // Given
        val expected = DndState(listOf(fighter(PLAYER)), Coins.of(250), Difficulty.Hard)

        // When
        val actual = expected.after(DndEvent.Moved(PLAYER, Square(5, 5), 15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move spends no feet or more`() {
        // Given
        val expected = "A move spends no feet or more, not -5"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { DndEvent.Moved(PLAYER, Square(5, 5), -5) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fights apart only in the feet moved are not the same`() {
        // Given
        val placed = aFight(fighter(PLAYER), goblin(GOBLIN)).after(DndEvent.Moved(PLAYER, Square(0, 0), 0))
        val expected = placed.combat

        // When
        val actual = placed.after(DndEvent.Moved(PLAYER, Square(0, 0), 5)).combat

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `fights apart only in their ground are not the same`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(GOBLIN))
        val combat = checkNotNull(fight.combat)
        val expected = combat

        // When
        val actual = Combat(
            combat.encounter, combat.order, combat.index, combat.round, placed(10, 10), openGround(11, 10),
            combat.options, combat.loot, combat.calmRounds, emptyMap(), null,
            combat.dropped,
        )

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a creature can't have moved less than no feet`() {
        // Given
        val combat = checkNotNull(aFight(fighter(PLAYER), goblin(GOBLIN)).combat)
        val expected = "A creature can't have moved less than no feet"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Combat(
                combat.encounter, combat.order, combat.index, combat.round, combat.placement, combat.terrain,
                combat.options, combat.loot, combat.calmRounds, mapOf(PLAYER to -5), null,
                combat.dropped,
            )
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
