package com.yonatankarp.reroll.headless

import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals

// The moments of the recorded goblin ambush the Kotlin game cannot reach as recorded yet, each with what it waits on.
// Each is compared as the reachable moments are, so it runs as soon as what it waits on lands.
class RecordedMomentsAwaitedTest {
    @Ignore // Waits on the companions' Fighting Style feat drawn at their second level, which this run draws without.
    @Test
    fun `the companions' sheets at the camp are shown as recorded`() {
        // Given
        val expected = recordedView("camp").at("party").items().drop(1)

        // When
        val actual = u8a.waitingOn("scene:camp").party.recorded().items().drop(1)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on rests taken from a scene (S10): the camp's short rest is not among its decision's options.
    @Test
    fun `the short rest's choices are shown as recorded`() {
        // Given
        val expected = recordedView("short-rest").at("choices")

        // When
        val actual = u8a.waitingOn("dnd5.5e:shortRest").choices.recordedGroups()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on rests taken from a scene (S10) and on attunement (D36): the gear is changed in the camp's rest.
    @Test
    fun `the party's sheets while the gear is changed are shown as recorded`() {
        // Given
        val expected = recordedView("sheet-changing-gear").at("party")

        // When
        val actual = u8a.waitingOn("dnd5.5e:gear").party.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on rests taken from a scene (S10) and on attunement (D36): the ring is attuned in the camp's rest.
    @Test
    fun `the party's sheets at the camp after the rest are shown as recorded`() {
        // Given
        val expected = recordedView("camp-after-the-rest").at("party")

        // When
        val actual = u8a.after("finish").party.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on typed names kept on the characters (S8): a companion is called by its id here.
    @Test
    fun `the companions are called in the rolls by the names their party gave them`() {
        // Given
        val recorded = recordedView("rolls").at("rolls").items()
        val expected = recorded.take(CAMP_REST_STARTS)

        // When
        val actual = u8a.last.rolls.recordedRolls().items().take(CAMP_REST_STARTS)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on rests taken from a scene (S10): the five answers of the camp's rest are not given.
    @Test
    fun `the run lists the rolls of as many answers as were recorded`() {
        // Given
        val expected = recordedView("rolls").at("rolls").items().size

        // When
        val actual = u8a.last.rolls.size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** The answer, counted from the start, at which the recorded run began its rest at the camp. */
        const val CAMP_REST_STARTS = 13
    }
}
