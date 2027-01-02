package com.yonatankarp.reroll.dnd.view.words

import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.view.anEffect
import kotlin.test.Test
import kotlin.test.assertEquals

// A creature in another shape of its own stat block is marked by the name its stat block prints the shape by.

class ShapeMarkTest {
    @Test
    fun `a creature in its wolf shape is marked in wolf form`() {
        // Given
        val shape = anEffect("printed@3", ActiveEffect.What.Changes(Modifier.Shape("wolf")))
        val expected = "in wolf form"

        // When
        val actual = shape.mark

        // Then
        assertEquals(expected, actual)
    }
}
