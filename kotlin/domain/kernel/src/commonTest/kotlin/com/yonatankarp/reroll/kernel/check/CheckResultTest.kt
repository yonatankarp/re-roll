package com.yonatankarp.reroll.kernel.check

import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.kernel.system.Landed
import com.yonatankarp.reroll.kernel.system.Spin
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckResultTest {
    @Test
    fun keepsItsEventsAndFramesWhenTheCallersCollectionsChange() {
        // Given
        val events = mutableListOf(Occurrence.Own(Landed("heads")), Occurrence.Told(NarrativeEvent.GmOpportunity))
        val frames = mutableListOf<Frame>(Spin(1), Spin(2))
        val result = CheckResult(Outcomes.Key("heads"), events, frames)
        val expectedEvents = listOf(Occurrence.Own(Landed("heads")), Occurrence.Told(NarrativeEvent.GmOpportunity))
        val expectedFrames = listOf<Frame>(Spin(1), Spin(2))

        // When
        events.clear()
        events += Occurrence.Own(Landed("tails"))
        frames.clear()
        frames += Spin(3)
        val actualEvents = result.events
        val actualFrames = result.frames

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedFrames, actualFrames)
    }
}
