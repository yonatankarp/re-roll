package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.gatehouse
import com.yonatankarp.reroll.story.fixtures.gatehouseStories
import kotlin.test.Test
import kotlin.test.assertEquals

private fun decisionAt(story: String) =
    when (val offer = gatehouse().offer(gatehouseStories().getValue(story), d6Rules())) {
        is StoryDecision.Asked -> offer.decision
        StoryDecision.Ending, StoryDecision.DeadEnd -> error("Nothing is asked at $story")
    }

class OfferAgainTest {
    // The story is asked from where it stands each time, so asking twice from one place must give one decision.
    @Test
    fun `a story asked twice from where it stands offers the same decision`() {
        // Given
        val expected = decisionAt("at the gate")

        // When
        val actual = decisionAt("at the gate")

        // Then
        assertEquals(expected, actual)
    }
}
