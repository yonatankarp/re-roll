package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
import com.yonatankarp.reroll.run.fixtures.crossing
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.onTheFerry
import kotlin.test.Test
import kotlin.test.assertEquals

class GameStoryEventsTest {
    // The party comes to the ferry a second time: the story counts two visits, and the dice, what waits and the
    // player's luck are as they were.
    @Test
    fun `what happens to the story moves the story on and nothing else`() {
        // Given
        val game = Game(WatchedSystem(), crossing)
        val onTheFerry = aRunOnTheFerry()
        val expected = aRunOnTheFerry(story = onTheFerry().apply(entered("ferry")))

        // When
        val actual = game.apply(onTheFerry, Happened.OfStory(entered("ferry")))

        // Then
        assertEquals(expected, actual)
    }
}
