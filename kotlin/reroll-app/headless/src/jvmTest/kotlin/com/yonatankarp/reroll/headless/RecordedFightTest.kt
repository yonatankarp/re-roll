package com.yonatankarp.reroll.headless

import kotlin.test.Test
import kotlin.test.assertEquals

// The goblin ambush's fight played from seed u8a, as its views were recorded: what the live board shows at each moment
// the run reaches as recorded is what the recorded view shows, field by field, but for what waits on something named.
class RecordedFightTest {
    @Test
    fun `the board on the hero's first turn is shown as recorded, but for what waits on something named`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:turn:player").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board on the hero's first turn as first recorded, before a fighter's dying was, is shown so too`() {
        // Given
        val recorded = recordedView("combat-first-turn").at("combat")

        // When
        val shown = withoutFighters(u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), setOf("dying"))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board once the hero's dagger struck is shown as recorded, but for what waits on something named`() {
        // Given
        val recorded = recordedView("combat-struck").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:turn:player:1:b0").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board on the hero's second turn is shown as recorded, but for what waits on something named`() {
        // Given
        val recorded = recordedView("combat-round-two").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:turn:player:2").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the fight began is shown as recorded, but for what waits on something named`() {
        // Given
        val recorded = recordedView("combat-begun").at("combat")

        // When
        val shown = u8a.waitingOn("dnd5.5e:reaction:player:initiative").combat.recorded()
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the fight shows no board once it is won`() {
        // Given
        val expected = recordedView("combat-won").at("combat")

        // When
        val actual = u8a.first { it.pending?.id.orEmpty().startsWith("dnd5.5e:found:") }.combat.recorded()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hero's own rolls are thrown as the hero's, every other roll as another's`() {
        // Given
        val expected = recordedView("rolls").at("rolls").items().map { rolls ->
            rolls.items().map { it.at("actor") == HERO && it.at("label") != DAMAGE_TAKEN }
        }

        // When
        val actual = u8aRollsAsRecorded().recordedMine()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val HERO = "Corin Vale"
        const val DAMAGE_TAKEN = "Damage taken"
    }
}
