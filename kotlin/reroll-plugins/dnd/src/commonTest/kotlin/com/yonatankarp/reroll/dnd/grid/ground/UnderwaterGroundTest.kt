package com.yonatankarp.reroll.dnd.grid.ground

import com.yonatankarp.reroll.dnd.grid.GridSize
import com.yonatankarp.reroll.dnd.grid.Square
import kotlin.test.Test
import kotlin.test.assertEquals

// Ground turned wholly underwater: a strip of three squares, the first shallow water and the last deep.

private val THE_STRIP = Terrain(
    GridSize(3, 1), Walls(emptySet(), emptySet()), emptySet(), emptySet(), emptySet(),
    shallow = setOf(Square(0, 0)), deep = setOf(Square(2, 0)),
)

class UnderwaterGroundTest {
    @Test
    fun `ground wholly underwater is deep water on every square and shallow on none`() {
        // Given
        val expected = emptySet<Square>() to setOf(Square(0, 0), Square(1, 0), Square(2, 0))

        // When
        val actual = THE_STRIP.underwater().let { it.shallow to it.deep }

        // Then
        assertEquals(expected, actual)
    }
}
