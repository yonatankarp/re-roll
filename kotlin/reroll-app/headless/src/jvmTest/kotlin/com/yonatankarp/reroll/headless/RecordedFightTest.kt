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
    fun `the board as the hero is asked where to move is shown as first recorded, each square to walk to answering it`() {
        // Given
        val recorded = recordedView("combat-moving").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MOVE).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown, onSquares = true)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board once the hero walked is shown as first recorded, but for what waits on something named`() {
        // Given
        val recorded = recordedView("combat-walked").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MOVE).given(WALKED_TO).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the hero aims the first missile at the goblin chief is shown as first recorded, picking bar and all`() {
        // Given
        val recorded = recordedView("combat-picking").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(MISSILES).given(ONE_AT_THE_CHIEF).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board once every missile is aimed at the goblin chief is shown as first recorded, ready to cast`() {
        // Given
        val recorded = recordedView("combat-picked").at("combat")

        // When
        val shown = withoutFighters(
            firstTurn.given(MISSILES).given(ONE_AT_THE_CHIEF).given(ONE_AT_THE_CHIEF).given(ONE_AT_THE_CHIEF).combat.recorded(),
            setOf(DYING),
        )
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the board as the hero aims sleep is shown as first recorded, but for the squares to aim at`() {
        // Given
        val recorded = recordedView("combat-aiming").at("combat")

        // When
        val shown = withoutFighters(firstTurn.given(SLEEP).combat.recorded(), setOf(DYING))
        val (expected, actual) = comparableFights(recorded, shown)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `as the hero aims sleep nothing on the board casts it, so a click on the chief or a dropped token turns nothing loose`() {
        // Given
        val expected = listOf(BACK)

        // When
        val board = firstTurn.given(SLEEP).combat
        val actual = board?.board?.spots.orEmpty().flatMap { it.answers }.map { it.value } +
            board?.fighters.orEmpty().flatMap { it.aimedAt }.map { it.value }

        // Then
        assertEquals(expected, actual)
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
        /** The hero's first turn of the fight, before anything is done with it. */
        val firstTurn get() = u8a.waitingOn("dnd5.5e:turn:player")
        /** Whether a fighter is dying, recorded only after the boards of acting on them were first recorded. */
        const val DYING = "dying"
        const val MOVE = "move"
        const val WALKED_TO = "7,4"
        const val MISSILES = "spell:srd52:spell/magic-missile|pick"
        const val ONE_AT_THE_CHIEF = "+rearguard:chief-1"
        const val SLEEP = "spell:srd52:spell/sleep|aim"
        /** Turning back from aiming an area, the one answer on its board until the rules show where it lands (#284 R1). */
        const val BACK = "back"
        const val HERO = "Corin Vale"
        const val DAMAGE_TAKEN = "Damage taken"
    }
}
