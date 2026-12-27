package com.yonatankarp.reroll.run.turn

import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.popped
import com.yonatankarp.reroll.run.fixtures.story
import kotlin.test.Test
import kotlin.test.assertEquals

class TurnTest {
    @Test
    fun `a turn keeps what happened when the callers list changes`() {
        // Given
        val given = mutableListOf(popped, story(entered("ferry")), popped)
        val turn = Turn(aRunOnTheFerry(), given, null)
        val expected = listOf(popped, story(entered("ferry")), popped)

        // When
        given.reverse()
        given.removeLast()
        val actual = turn.events

        // Then
        assertEquals(expected, actual)
    }
}
