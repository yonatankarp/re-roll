package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.HAUNTED_HOUSE
import com.yonatankarp.reroll.application.fixtures.Keeping
import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.StoppedClock
import com.yonatankarp.reroll.application.fixtures.answering
import com.yonatankarp.reroll.application.fixtures.session
import com.yonatankarp.reroll.application.port.input.save.SaveName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

// Four other runs of the house autosaved, then a fight retried four times from the one save the player kept before it.
class RetryFromASaveTest {
    private val keeping = Keeping()
    private val othersAutosaves = (1..4).map { SaveName(HAUNTED_HOUSE, "other-$it-autosave") }

    init {
        (1..4).forEach { minute ->
            AutosaveService(keeping.chest, StoppedClock(NOON + minute.minutes))(keeping.aRunOf(HAUNTED_HOUSE, "other-$minute"))
        }
    }

    @Test
    fun `retrying from a save again and again keeps the autosaves of every other run`() {
        // Given
        val hallway = keeping.aRunOf(HAUNTED_HOUSE, "bot-3")
        SaveRunService(keeping.chest, StoppedClock(NOON + 9.minutes))(hallway, "hallway")
        AutosaveService(keeping.chest, StoppedClock(NOON + 10.minutes))(hallway.answering("0"))
        val loadRun = LoadRunService(keeping.shelf, keeping.chest)
        val expected = othersAutosaves

        // When
        (1..4).forEach { retry ->
            val taken = loadRun(SaveName(HAUNTED_HOUSE, "hallway")).session
            AutosaveService(keeping.chest, StoppedClock(NOON + (10 + retry).minutes))(taken.answering(if (retry % 2 == 0) "0" else "1"))
        }
        val actual = othersAutosaves.filter { it in keeping.chest.names }

        // Then
        assertEquals(expected, actual)
    }
}
