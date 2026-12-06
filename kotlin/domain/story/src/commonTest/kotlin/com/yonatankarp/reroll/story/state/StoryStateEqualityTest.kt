package com.yonatankarp.reroll.story.state

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.story.fixtures.after
import com.yonatankarp.reroll.story.fixtures.attitudeAdjusted
import com.yonatankarp.reroll.story.fixtures.beatFired
import com.yonatankarp.reroll.story.fixtures.becomingBusy
import com.yonatankarp.reroll.story.fixtures.busy
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.encounterEnded
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.opening
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.secretRevealed
import kotlin.test.Test
import kotlin.test.assertEquals

class StoryStateEqualityTest {
    // The busy story, made twice from its events: a run that holds one stands where a run that holds the other does.
    @Test
    fun `two stories the same things happened to are the same story`() {
        // Given
        val expected = busy()

        // When
        val actual = busy()

        // Then
        assertEquals(expected, actual)
    }

    // Each row but the first changes one part of the busy story alone. Leaving the hall last and the attic last
    // makes the same visits, two to the hall and one to the attic, and ends in another scene.
    @Test
    fun `a story differs from one where anything else happened`() {
        // Given
        val busy = busy()
        val becameBusy = opening().after(*becomingBusy(), beatFired("toll"))
        val leftTheHallLast = opening()
            .after(entered("hall"), entered("hall"), entered("attic"), *becomingBusy().drop(3).toTypedArray())
            .after(beatFired("toll"))
            .apply(encounterEnded("mob", Encounter.Outcome.Flee))
        val others = mapOf(
            "in another scene" to busy.after(entered("attic")),
            "in another scene after the same visits" to leftTheHallLast,
            "the dread further on" to busy.after(clockAdvanced("dread", 3)),
            "the crow otherwise disposed" to busy.after(attitudeAdjusted("crow", 4)),
            "more oil" to busy.after(resourceAdjusted("oil", 2)),
            "another secret out" to busy.after(secretRevealed("bell")),
            "another beat fired" to busy.after(beatFired("dawn")),
            "a hall visited once more" to busy.after(entered("attic"), entered("hall")),
            "a flag put out" to busy.after(flagSet("lit", false)),
            "the mob beaten" to becameBusy.apply(encounterEnded("mob", Encounter.Outcome.Victory)),
            "no encounter over yet" to becameBusy,
            "over" to busy.after(StoryEvent.AdventureEnded(EndReason.Ending)),
        )
        val expected = others.mapValues { false }

        // When
        val actual = others.mapValues { (_, other) -> other == busy }

        // Then
        assertEquals(expected, actual)
    }
}
