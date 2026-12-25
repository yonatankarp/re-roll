package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Ground with water: a save keeps its shallow and its deep squares, and ground with none is written as it always was,
// with no word of water.

private val WET_GROUND = Terrain(
    THE_GROUND.grid, THE_GROUND.walls, THE_GROUND.difficult, THE_GROUND.half, THE_GROUND.threeQuarters, THE_GROUND.dim,
    THE_GROUND.dark, shallow = setOf(Square(2, 7), Square(3, 7)), deep = setOf(Square(2, 8)),
)

private val A_FIGHT_BY_THE_WATER = Combat(
    THE_REARGUARD, listOf(ActorId.PLAYER, THE_GOBLIN, THE_ROGUE), 0, 1, THE_PLACEMENT, WET_GROUND, SOMEWHERE_TO_FLEE, null, 0,
    emptyMap(), null, emptyList(),
)

class WaterSavedTest {
    @Test
    fun `a fight by shallow and deep water reads back with its water`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR), combat = A_FIGHT_BY_THE_WATER))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `ground with no water is written with no word of it`() {
        // Given
        val expected = listOf(false, false)

        // When
        val actual = listOf("shallow" in THE_GROUND.stored.fields, "deep" in THE_GROUND.stored.fields)

        // Then
        assertEquals(expected, actual)
    }
}
