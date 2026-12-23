package com.yonatankarp.reroll.headless

import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals

// What the board of the recorded goblin ambush shows that the live board cannot show yet, each with what it waits on.
// Each compares only what it waits on, so it runs as soon as that lands.
class RecordedFightAwaitedTest {
    @Ignore // Waits on the view of a fight being given the decision it waits on (#284 S0) and the board answering it (S3).
    @Test
    fun `the board on the hero's first turn answers the decision as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) = onlyAside(recorded, u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), DECIDING)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Test
    fun `the foes on the hero's first turn show their pictures and kinds as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) = onlyAside(recorded, u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), TOKENS)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the rules showing reach, cover with the Armor Class it gives, the walks that give Opportunity
    // Attacks (#284 R1).
    @Test
    fun `the board on the hero's first turn shows reach, cover and risky squares as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) =
            onlyAside(recorded, u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), RULES_READS + ARMOUR)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // Waits on the rules keeping the battle map's picture and crop (#284 R2).
    @Test
    fun `the board on the hero's first turn is drawn on the road's map as recorded`() {
        // Given
        val recorded = recordedView("combat-first-round").at("combat")

        // When
        val (expected, actual) = onlyAside(recorded, u8a.waitingOn("dnd5.5e:turn:player").combat.recorded(), MAP)

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    @Ignore // bot-6 leaves the old recording at Tobin's first turn on purpose (D30l2, Command as built): the old game's
    // Tobin cast Command, whose save drew a die, this one casts Bless, which draws none, so every later draw moves back
    // one. Since #359 it leaves the recording earlier, at the hero's Heroic Inspiration reroll, which rolls one d20 here
    // and two there; the cues up to the first die after it play as recorded (RecordedCuesTest), and the whole as this
    // game recorded it (RecordedAfterTheRerollTest).
    @Test
    fun `the hero and lys falling and the hero healed from seed bot-6 play as recorded to the hero's turn, once seed bot-6 casts as the old game did`() {
        // Given
        val recorded = recordedView("combat-dying").at("cues")

        // When
        val (expected, actual) = comparableCues(recorded, bot6.waitingOn("dnd5.5e:turn:player:2").cues.recorded())

        // Then
        assertEquals(expected, actual, differences(expected, actual).joinToString("\n"))
    }

    private companion object {
        /** A fighter's Armor Class, which counts its cover in when recorded with it. */
        val ARMOUR = AsideInAFight(fighter = setOf("armour"))
    }
}
