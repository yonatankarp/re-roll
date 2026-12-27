package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.HeldChest
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

// Two runs autosaved at once into saves that hold every write: the haunted house from bot-3, being left, and from bot-5.
class AutosaveTogetherTest {
    private val keeping = Keeping()

    @Test
    fun `a run autosaved while another runs autosave is still writing waits for it`() {
        // Given
        val chest = HeldChest()
        val autosave = AutosaveService(chest, StoppedClock())
        val leaving = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
        val next = keeping.aRunOf(HAUNTED_HOUSE, "bot-5")
        val writing = thread(isDaemon = true) { autosave(leaving) }
        check(chest.first.await(10, SECONDS)) { "The first autosave never began writing" }
        val expected = 1 to Thread.State.BLOCKED

        // When
        val waiting = thread(isDaemon = true) { autosave(next) }
        val actual = try {
            // It stops running once it waits its turn, or once it has begun writing and waits on the held chest.
            val deadline = TimeSource.Monotonic.markNow() + 10.seconds
            while ((waiting.state == Thread.State.NEW || waiting.state == Thread.State.RUNNABLE) && deadline.hasNotPassedNow()) {
                Thread.onSpinWait()
            }
            chest.begun.get() to waiting.state
        } finally {
            chest.release()
            writing.join(10_000)
            waiting.join(10_000)
        }

        // Then
        assertEquals(expected, actual)
    }
}
