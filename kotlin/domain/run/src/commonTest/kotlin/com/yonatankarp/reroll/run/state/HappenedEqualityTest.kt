package com.yonatankarp.reroll.run.state

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.fixtures.ended
import com.yonatankarp.reroll.run.fixtures.entered
import com.yonatankarp.reroll.run.fixtures.luckChanged
import com.yonatankarp.reroll.run.fixtures.round
import kotlin.test.Test
import kotlin.test.assertEquals

class HappenedEqualityTest {
    // Each pair is made apart, from parts that are equal and not the same.
    @Test
    fun `two things that happened alike are equal`() {
        // Given
        val pairs = mapOf(
            "to the run" to
                (
                    Happened.OfRun(RunEvent.FramePushed(round("rats", "rat"))) to
                        Happened.OfRun(RunEvent.FramePushed(round("rats", "rat")))
                    ),
            "to the story" to (Happened.OfStory(entered("ferry")) to Happened.OfStory(entered("ferry"))),
            "under the rules" to (
                Happened.OfSystem(Occurrence.Own(luckChanged("player", 1))) to
                    Happened.OfSystem(Occurrence.Own(luckChanged("player", 1)))
                ),
        )
        val expected = pairs.mapValues { true }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `something that happened differs from anything else that happened`() {
        // Given
        val pairs = mapOf(
            "to the run" to
                (Happened.OfRun(RunEvent.FramePushed(round("rats", "rat"))) to Happened.OfRun(RunEvent.FramePopped)),
            "to the story" to (Happened.OfStory(entered("ferry")) to Happened.OfStory(entered("shore"))),
            "under the rules" to (
                Happened.OfSystem(Occurrence.Told(ended("rats", Encounter.Outcome.Victory))) to
                    Happened.OfSystem(Occurrence.Told(NarrativeEvent.GmOpportunity))
                ),
        )
        val expected = pairs.mapValues { false }

        // When
        val actual = pairs.mapValues { (_, pair) -> pair.first == pair.second }

        // Then
        assertEquals(expected, actual)
    }
}
