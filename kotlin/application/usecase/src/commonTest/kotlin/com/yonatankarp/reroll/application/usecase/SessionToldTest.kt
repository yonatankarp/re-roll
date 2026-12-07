package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.ECHOING_HALL
import com.yonatankarp.reroll.application.fixtures.HALL
import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.aRunOf
import com.yonatankarp.reroll.application.fixtures.aSceneScreen
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.choice
import com.yonatankarp.reroll.application.fixtures.screen
import kotlin.test.Test
import kotlin.test.assertEquals

class SessionToldTest {
    private val door = "The door is warm to the touch, and something knocks back."
    private val footsteps = "Slow footsteps cross the floor above, though the house has no upstairs."

    @Test
    fun `trying the cellar door as the dread rises tells of the door and then of the footsteps the story cuts to`() {
        // Given
        val expected = aSceneScreen("footsteps-above", footsteps, listOf(door, footsteps), choice("0", "Keep moving"))

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-3").answering("0").screen

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `talking the caretaker round tells only of the door it leads to`() {
        // Given
        val expected = listOf(door)

        // When
        val actual = aRunOf(HAUNTED_HOUSE, "bot-0").answering("1").told

        // Then
        assertEquals(expected, actual)
    }

    // Waiting goes back into the hall, and the story cuts to it again: two visits, each told.
    @Test
    fun `waiting in the hall the first time tells of it echoing twice`() {
        // Given
        val expected = listOf(ECHOING_HALL, ECHOING_HALL)

        // When
        val actual = aRunOf(HALL, "e1").answering("0").told

        // Then
        assertEquals(expected, actual)
    }
}
