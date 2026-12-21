package com.yonatankarp.reroll.dnd.grid.area

import com.yonatankarp.reroll.dnd.grid.area.Area.Shape
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Cone
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Cube
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Emanation
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Line
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Ring
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Sphere
import com.yonatankarp.reroll.dnd.grid.area.Area.Shape.Wall
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AreaTest {
    @Test
    fun `an area smaller than a square cannot be built`() {
        // Given
        val shapes = listOf<() -> Shape>(
            { Sphere(4) }, { Cube(0) }, { Emanation(-5) }, { Ring(4) }, { Cone(4) },
            { Wall(4, 5) }, { Wall(5, 4) }, { Line(4, 5) }, { Line(5, 4) },
        )
        val expected = listOf(4, 0, -5, 4, 4, 4, 4, 4, 4).map { "An area is at least 5 feet each way, not $it" }

        // When
        val actual = shapes.map { build -> assertFailsWith<IllegalArgumentException> { build() }.message }

        // Then
        assertEquals<List<String?>>(expected, actual)
    }
}
