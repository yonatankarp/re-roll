package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

class SystemResultTest {
    @Test
    fun `keeps its events and what comes next when the callers collections change`() {
        // Given
        val events = mutableListOf(Occurrence.Own(Landed("heads")), Occurrence.Told(NarrativeEvent.GmOpportunity))
        val next = mutableListOf(Next.Run(Spin(1)), Next.Run(Spin(2)))
        val result = SystemResult(events, next)
        val expectedEvents = listOf(Occurrence.Own(Landed("heads")), Occurrence.Told(NarrativeEvent.GmOpportunity))
        val expectedNext = listOf(Next.Run(Spin(1)), Next.Run(Spin(2)))

        // When
        events.clear()
        events += Occurrence.Own(Landed("tails"))
        next.clear()
        next += Next.Run(Spin(3))
        val actualEvents = result.events
        val actualNext = result.next

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedNext, actualNext)
    }
}
