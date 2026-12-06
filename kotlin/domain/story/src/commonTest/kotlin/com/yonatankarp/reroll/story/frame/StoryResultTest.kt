package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.state.StoryEvent
import kotlin.test.Test
import kotlin.test.assertEquals

class StoryResultTest {
    @Test
    fun `keeps its events and frames when the callers lists change`() {
        // Given
        val events = mutableListOf<StoryEvent>(flagSet("lit", true), entered("attic"))
        val frames = mutableListOf<StoryFrame<Nothing>>(StoryFrame.EnterScene(sceneId("attic")), StoryFrame.Director)
        val result = StoryResult<Nothing, Nothing>(events = events, frames = frames)
        val expectedEvents = listOf(flagSet("lit", true), entered("attic"))
        val expectedFrames = listOf(StoryFrame.EnterScene(sceneId("attic")), StoryFrame.Director)

        // When
        events.reverse()
        events += entered("cellar")
        frames.removeFirst()
        val actualEvents = result.events
        val actualFrames = result.frames

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedFrames, actualFrames)
    }
}
