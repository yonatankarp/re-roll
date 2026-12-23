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

    @Ignore // Waits on the content's token pictures being read (#284 S5).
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
    // Attacks, and what the party sees now (#284 R1).
    @Test
    fun `the board on the hero's first turn shows reach, cover, risky squares and what is seen now as recorded`() {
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

    private companion object {
        /** A fighter's Armor Class, which counts its cover in when recorded with it. */
        val ARMOUR = AsideInAFight(fighter = setOf("armour"))
    }
}
