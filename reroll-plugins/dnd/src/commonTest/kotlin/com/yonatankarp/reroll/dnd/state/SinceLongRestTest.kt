package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals

class SinceLongRestTest {
    @Test
    fun `the hours since the last long rest are counted by the rests that end`() {
        // Given: each rest that ends, and the hours since the last long rest after it
        val table = listOf(
            DndEvent.RestFinished(Rest.Short, 1) to null,
            DndEvent.RestFinished(Rest.Long, 8) to 8,
            DndEvent.RestFinished(Rest.Short, 1) to 9,
            DndEvent.RestFinished(Rest.Short, 1) to 10,
            DndEvent.RestFinished(Rest.Long, 4) to 4,
            DndEvent.RestFinished(Rest.Short, 1) to 5,
        )
        val expected = table.map { (_, since) -> since }

        // When
        val actual = table.runningFold(DndState(listOf(hero()))) { state, (event, _) -> state.apply(event) }
            .drop(1).map { it.sinceLongRest }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `before any rest no hours are counted`() {
        // Given
        val expected = null

        // When
        val actual = DndState(listOf(hero())).sinceLongRest

        // Then
        assertEquals(expected, actual)
    }
}
