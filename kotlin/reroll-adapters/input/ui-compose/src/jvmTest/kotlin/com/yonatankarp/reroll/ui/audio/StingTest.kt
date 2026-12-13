package com.yonatankarp.reroll.ui.audio

import com.yonatankarp.reroll.ui.fixtures.THE_CHIEFS_SWING
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.THE_THROW_TAKEN
import com.yonatankarp.reroll.ui.fixtures.aThrowInTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import kotlin.test.Test
import kotlin.test.assertEquals

// The old road: the hill path leads into the fight, turning home ends the adventure, a blade in the fight defeats the
// hero, and the ditch runs into a dead end.
class StingTest {
    @Test
    fun `a page turns as the story comes to a new scene`() {
        // Given
        val road = aWalkOnTheOldRoad()
        val expected = Sting.Page

        // When
        val actual = Sting.between(road, road.walkedTo("fight"), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing sounds while the story stays in its scene`() {
        // Given
        val road = aWalkOnTheOldRoad()
        val expected: Sting? = null

        // When
        val actual = Sting.between(road, road.walkedTo("road"), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ending sounds in place of the page`() {
        // Given
        val road = aWalkOnTheOldRoad()
        val expected = Sting.Victory

        // When
        val actual = Sting.between(road, road.walkedTo("home"), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ending already reached sounds no more`() {
        // Given
        val home = aWalkOnTheOldRoad().walkedTo("home")
        val expected: Sting? = null

        // When
        val actual = Sting.between(home, home, begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a defeat sounds in place of the page`() {
        // Given
        val fight = aWalkIntoTheFight()
        val expected = Sting.Defeat

        // When
        val actual = Sting.between(fight, fight.walkedTo("fallen"), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead end turns only the page`() {
        // Given
        val fight = aWalkIntoTheFight()
        val expected = Sting.Page

        // When
        val actual = Sting.between(fight, fight.walkedTo("hollow"), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run begun again is no moment`() {
        // Given
        val fight = aWalkIntoTheFight()
        val expected: Sting? = null

        // When
        val actual = Sting.between(fight, aWalkOnTheOldRoad(), begun = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the first scene heard is no moment`() {
        // Given
        val expected: Sting? = null

        // When
        val actual = Sting.between(null, aWalkOnTheOldRoad(), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dice clatter as the player's own d20 is thrown`() {
        // Given
        val fight = aThrowInTheFight(listOf(THE_DAGGER_THROWN))
        val expected = Sting.Dice

        // When
        val actual = Sting.between(fight, fight.walkedTo(THE_THROW_TAKEN), begun = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no dice clatter for a foe's roll`() {
        // Given
        val fight = aThrowInTheFight(listOf(THE_CHIEFS_SWING))
        val expected: Sting? = null

        // When
        val actual = Sting.between(fight, fight.walkedTo(THE_THROW_TAKEN), begun = false)

        // Then
        assertEquals(expected, actual)
    }
}
