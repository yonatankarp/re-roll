package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.HeldChest
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals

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
        val writing = thread { autosave(leaving) }
        chest.first.await()
        val expected = 1

        // When
        val waiting = thread { autosave(next) }
        // It stops running only once it waits its turn, or once it has begun writing and waits on the held chest.
        while (waiting.state == Thread.State.NEW || waiting.state == Thread.State.RUNNABLE) Thread.onSpinWait()
        val actual = chest.begun.get()
        chest.release()
        writing.join()
        waiting.join()

        // Then
        assertEquals(expected, actual)
    }
}
