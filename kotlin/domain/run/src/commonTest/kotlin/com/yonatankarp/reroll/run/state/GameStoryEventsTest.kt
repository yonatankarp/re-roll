package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.run.fixtures.WatchedSystem
import com.yonatankarp.reroll.run.fixtures.aRunOnTheFerry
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
        val game = Game(WatchedSystem())
        val onTheFerry = aRunOnTheFerry()
        val expected = aRunOnTheFerry(story = onTheFerry().apply(entered("ferry")))

        // When
        val actual = game.apply(onTheFerry, Happened.OfStory(entered("ferry")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what happens to the story is not handed to the rule system`() {
        // Given
        val system = WatchedSystem()
        val expected = emptyList<Any>()

        // When
        Game(system).apply(aRunOnTheFerry(), Happened.OfStory(entered("shore")))
        val actual = system.folded

        // Then
        assertEquals(expected, actual)
    }
}
