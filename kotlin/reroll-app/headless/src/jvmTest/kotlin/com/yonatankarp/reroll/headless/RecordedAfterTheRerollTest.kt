package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush from seeds u8a and bot-6 after the hero's Heroic Inspiration reroll, as this game recorded it: the
// board, the cues, the rolls and the party's sheets each moment shows are those recorded. u8a's fight now ends in its
// first round, so it has no second round to show. Its casters' sheets are compared with the focus each sets out with
// added (StartingFocus.kt, #238), and the find after the fight is numbered one later for it.
class RecordedAfterTheRerollTest {
    @Test
    fun `the board once the hero's rerolled dagger struck is shown as recorded`() {
        // Given
        val expected = viewAfterTheReroll("combat-struck").at("combat")

        // When
        val actual = u8a.waitingOn("dnd5.5e:turn:player:1:b0").combat.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the hero's rerolled dagger striking plays as recorded`() {
        // Given
        val expected = viewAfterTheReroll("combat-struck").at("cues")

        // When
        val actual = u8a.waitingOn("dnd5.5e:turn:player:1:b0").cues.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the fight won in the first round plays as recorded`() {
        // Given
        val expected = viewAfterTheReroll("combat-won").at("cues")

        // When
        val actual = u8a.waitingOn("dnd5.5e:found:6").cues.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `every roll of the run is listed under the answer it came in, in the order rolled, as recorded`() {
        // Given
        val expected = viewAfterTheReroll("rolls").at("rolls")

        // When
        val actual = u8a.last.rolls.recordedRolls()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the party's sheets at the camp are shown as recorded`() {
        // Given
        val expected = withTheStartingFocus(viewAfterTheReroll("camp").at("party"))

        // When
        val actual = u8a.waitingOn("scene:camp").party.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the party's sheets while the gear is changed are shown as recorded`() {
        // Given
        val expected = withTheStartingFocus(viewAfterTheReroll("sheet-changing-gear").at("party"))

        // When
        val actual = u8a.waitingOn("dnd5.5e:gear").party.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the party's sheets at the camp after the rest are shown as recorded`() {
        // Given
        val expected = withTheStartingFocus(viewAfterTheReroll("camp-after-the-rest").at("party"))

        // When
        val actual = u8a.after("finish").party.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the second round from seed bot-6 plays as recorded`() {
        // Given
        val expected = viewAfterTheReroll("combat-dying").at("cues")

        // When
        val actual = bot6.waitingOn("dnd5.5e:turn:player:2").cues.recorded()

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }
}
