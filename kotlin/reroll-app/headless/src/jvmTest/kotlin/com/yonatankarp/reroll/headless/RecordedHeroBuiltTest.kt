package com.yonatankarp.reroll.headless

import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals

// A hero built on the sheet from seed u8b, an elf wizard, as its views were recorded: each part of the sheet the player
// is walked through shows what the recorded view of it shows, field by field. The sheet is not drawn as a step of making
// a hero yet, so each waits on that view; its picks are then compared knowing that a pick here is swapped in place where
// the old game replaced the oldest, that heroes are unnamed until S8, and that the part looked at offers no way to it.
class RecordedHeroBuiltTest {
    private fun shownAfter(answers: Int) = u8b.sessions[answers].creation.recorded()

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the species part of the sheet is shown as recorded as the building begins`() {
        // Given
        val expected = recordedView("creation-species").at("creation")

        // When
        val actual = shownAfter(answers = 1)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the class part of the sheet is shown as recorded once the elf is chosen`() {
        // Given
        val expected = recordedView("creation-class").at("creation")

        // When
        val actual = shownAfter(answers = 3)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the background part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedView("creation-background").at("creation")

        // When
        val actual = shownAfter(answers = 5)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the abilities part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedView("creation-abilities").at("creation")

        // When
        val actual = shownAfter(answers = 6)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the skills and spells part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedView("creation-skills").at("creation")

        // When
        val actual = shownAfter(answers = 7)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the name part of the sheet is shown as recorded`() {
        // Given
        val expected = recordedView("creation-name").at("creation")

        // When
        val actual = shownAfter(answers = 8)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the hero sheet drawn as a step of making a hero: not built yet.
    @Test
    fun `the review of the sheet is shown as recorded`() {
        // Given
        val expected = recordedView("creation-review").at("creation")

        // When
        val actual = shownAfter(answers = 9)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }
}
