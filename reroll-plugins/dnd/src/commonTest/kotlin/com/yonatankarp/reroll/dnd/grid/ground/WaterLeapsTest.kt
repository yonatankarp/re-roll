package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// A strip of ground one square deep, a mover on its first square and the shore at its far end: shallow water a jump
// clears as it clears difficult terrain, and deep water walked over to a square by a swimmer or not.

private fun aStrip(shallow: Set<Square> = emptySet(), deep: Set<Square> = emptySet()) =
    Terrain(GridSize(4, 1), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(), shallow = shallow, deep = deep)

private val THE_WATER = setOf(Square(1, 0), Square(2, 0))

private val THE_SHORE = Square(3, 0)

class WaterLeapsTest {
    @Test
    fun `a standing jump of fifteen feet clears two squares of shallow water onto the shore`() {
        // Given
        val strip = aStrip(shallow = THE_WATER)
        val expected = 15

        // When
        val actual = strip.reachable(Square(0, 0), 30, emptySet(), emptySet(), squeeze = false, jump = LongJump(15, 15, 10), swim = null)
            .single { it.square == THE_SHORE }.feet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swimmer's walk over deep water to the shore costs what open ground would`() {
        // Given
        val strip = aStrip(deep = THE_WATER)
        val expected = 15

        // When
        val actual = strip.walksFrom(Square(0, 0), swims = true)[THE_SHORE]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk with no swimming over deep water to the shore costs double in the water`() {
        // Given
        val strip = aStrip(deep = THE_WATER)
        val expected = 25

        // When
        val actual = strip.walksFrom(Square(0, 0))[THE_SHORE]

        // Then
        assertEquals(expected, actual)
    }
}
