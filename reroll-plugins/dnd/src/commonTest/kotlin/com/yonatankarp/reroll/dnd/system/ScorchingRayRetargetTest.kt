package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.SCORCHING_RAY
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Scorching Ray's three rays spread, all aimed at a goblin of 10 Hit Points: the first drops it, so the next two go,
// on the wizard's turn, to the first foe in the order a ray reaches (120 feet, not behind Total Cover), or are lost.
// The wizard at level 5 (+6 to hit) knowing it alone; each ray a natural 15, the first dealing 11, the others 2.

private val AT_THE_SMALL_GOBLIN = DndFrame.CastAt(ActorId.PLAYER, SCORCHING_RAY.id, null, List(3) { GOBLIN_2 })

private fun aRayWizard() = aWizardOnlyKnowing(SCORCHING_RAY, 5, 40)

/** Whom each ray's attack roll went to, in order. */
private fun DndState.raysAt(): List<ActorId> = played(AT_THE_SMALL_GOBLIN, 15, 5, 6, 15, 1, 1, 15, 1, 1).events
    .mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.RollReported)?.against as? DndEvent.RollReported.Against.Attack }
    .map { it.target }

/** A wall down column 3, rows 0 to 4, between the wizard on 1,2 and a goblin on 5,2. */
private val THE_WALL = terrainOf(List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray()))

class ScorchingRayRetargetTest {
    @Test
    fun `the rays after the first pass over a goblin beyond 120 feet for one within it`() {
        // Given: a goblin 150 feet off first in the order, a third 75 feet off
        val fight = anArena(
            aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 35), aGoblin(GOBLIN_2) to Square(9, 1),
            aGoblin(GOBLIN_3, hp = 40) to Square(5, 20), terrain = openGround(40, 40),
        )
        val expected = listOf(GOBLIN_2, GOBLIN_3, GOBLIN_3)

        // When
        val actual = fight.raysAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only goblin left beyond 120 feet the rays after the first are lost`() {
        // Given
        val fight = anArena(
            aRayWizard() to Square(5, 5), aGoblin(hp = 40) to Square(5, 35), aGoblin(GOBLIN_2) to Square(9, 1),
            terrain = openGround(40, 40),
        )
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.raysAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rays after the first pass over a goblin behind total cover for one in the open`() {
        // Given: the goblin behind the wall first in the order
        val fight = anArena(
            aRayWizard() to Square(1, 2), aGoblin(hp = 40) to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 6),
            aGoblin(GOBLIN_3, hp = 40) to Square(1, 10), terrain = THE_WALL,
        )
        val expected = listOf(GOBLIN_2, GOBLIN_3, GOBLIN_3)

        // When
        val actual = fight.raysAt()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only goblin left behind total cover the rays after the first are lost`() {
        // Given
        val fight = anArena(
            aRayWizard() to Square(1, 2), aGoblin(hp = 40) to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 6),
            terrain = THE_WALL,
        )
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.raysAt()

        // Then
        assertEquals(expected, actual)
    }
}
