package com.yonatankarp.reroll.headless

import kotlin.io.path.readText
import kotlin.test.Test
import kotlin.test.assertEquals

class BehindTheScreenTest {
    @Test
    fun `an attacks line keeps its rolls and hit without the foes armor class`() {
        // Given
        val recorded = "Bram uses Heavy Crossbow on Goblin Chief: rolled 17, total 21 against AC 17, hit."
        val expected = "Bram uses Heavy Crossbow on Goblin Chief: rolled 17, total 21, hit."

        // When
        val actual = behindTheScreen(recorded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a checks line keeps its rolls and success without its dc`() {
        // Given
        val recorded = "Perception check: rolled 9, total 12 against DC 12, success."
        val expected = "Perception check: rolled 9, total 12, success."

        // When
        val actual = behindTheScreen(recorded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `small print telling a checks dc before it keeps the check`() {
        // Given
        val recorded = "On a dying ally beside you, a DC 10 Wisdom (Medicine) check makes them Stable."
        val expected = "On a dying ally beside you, a Wisdom (Medicine) check makes them Stable."

        // When
        val actual = behindTheScreen(recorded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the study small print as the earlier game recorded it keeps its success without its dc`() {
        // Given
        val recording = repository.resolve("testing/blackbox/earlier/dnd/goblin-ambush/smart-story-bot-0.json").readText()
        val recorded = requireNotNull(Regex("A check to recall what you know about a creature\\. On a DC \\d+ success[^\"]*").find(recording)).value
        val expected = "A check to recall what you know about a creature. On a success you learn its AC and what damage it resists."

        // When
        val actual = behindTheScreen(recorded)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line with no armor class or dc is left as it is, its other numbers and the ac it teaches included`() {
        // Given
        val recorded = "A check to recall what you know about a creature. On a success you learn its AC and what damage " +
            "it resists. Goblin Chief hits Hollis Brand for 7 slashing damage (AC 19)."
        val expected = recorded

        // When
        val actual = behindTheScreen(recorded)

        // Then
        assertEquals(expected, actual)
    }
}
