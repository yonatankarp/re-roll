package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight's start: its monsters join under ids of their own, everyone rolls Initiative (the party first, then the
// monsters as listed), and each side takes its place. Every expected roll and order is what the seed named gives.

private val PLAYER = ActorId.PLAYER

class FightStartTest {
    @Test
    fun `the fighter wins the initiative on the road and stands on the party's first start`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val goblins = listOf(aFreshGoblin(ROADSIDE_GOBLIN_1), aFreshGoblin(ROADSIDE_GOBLIN_2))
        val expected = Begun(
            aStart(
                ROADSIDE_FIGHT, goblins, listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2),
                placed(
                    16, 11,
                    PLAYER to Square(2, 4),
                    ROADSIDE_GOBLIN_1 to Square(9, 4),
                    ROADSIDE_GOBLIN_2 to Square(9, 6),
                ),
                PartyShare.of(0.705),
                saw = THE_ROAD_SEEN_FROM_ITS_WEST,
            ),
            listOf(d20(14), d20(9), d20(3)),
        )

        // When
        val actual = begunOn(fighter, ROADSIDE_FIGHT, "start-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rearguard fields a goblin warrior and the chief, each counted on its own line`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val monsters = listOf(aFreshGoblin(REARGUARD_GOBLIN), aFreshChief(REARGUARD_CHIEF))
        val expected = Begun(
            aStart(
                REARGUARD_FIGHT, monsters, listOf(REARGUARD_GOBLIN, PLAYER, REARGUARD_CHIEF),
                placed(
                    16, 11,
                    PLAYER to Square(5, 4),
                    REARGUARD_GOBLIN to Square(10, 2),
                    REARGUARD_CHIEF to Square(10, 7),
                ),
                PartyShare.of(0.5640000000000001),
                saw = THE_ROAD_SEEN_FROM_FURTHER_DOWN,
            ),
            listOf(d20(7), d20(14), d20(1)),
        )

        // When
        val actual = begunOn(fighter, REARGUARD_FIGHT, "start-1")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter ties a goblin and comes after it when it rolls lower`() {
        // Given: the fighter's 4 and 3 make 7 against the first goblin's 6 and 2 and the second's 16 and 2
        val fighter = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-9")
        val expected = listOf(ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1, PLAYER)

        // When
        val actual = fighter.combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's alert from its criminal background puts it ahead of the same roll`() {
        // Given: the rogue's 3 and 5 tie the first goblin's 6 and 2, and the rogue was listed first
        val rogue = aRunAs(SRD_ROGUE).fighting(ROADSIDE_FIGHT, "start-9")
        val expected = listOf(ROADSIDE_GOBLIN_2, PLAYER, ROADSIDE_GOBLIN_1)

        // When
        val actual = rogue.combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's smaller initiative leaves it last where the fighter's ties`() {
        // Given: 14 and the cleric's 2 against the goblins' 15 and 18, each with 2
        val cleric = aRunAs(SRD_CLERIC).fighting(ROADSIDE_FIGHT, "start-7")
        val expected = listOf(ROADSIDE_GOBLIN_2, ROADSIDE_GOBLIN_1, PLAYER)

        // When
        val actual = cleric.combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with the same rolls ties the first goblin and goes first of the two`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_FIGHT, "start-7")
        val expected = listOf(ROADSIDE_GOBLIN_2, PLAYER, ROADSIDE_GOBLIN_1)

        // When
        val actual = fighter.combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `without a map the goblins stand in a row facing the party thirty feet away`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val goblins = listOf(aFreshGoblin(ROADSIDE_GOBLIN_1), aFreshGoblin(ROADSIDE_GOBLIN_2))
        val expected = Begun(
            aStart(
                ROADSIDE_IN_ROWS, goblins, listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2),
                placed(
                    10, 9,
                    ROADSIDE_GOBLIN_1 to Square(3, 1),
                    ROADSIDE_GOBLIN_2 to Square(5, 1),
                    PLAYER to Square(4, 7),
                ),
                PartyShare.of(0.705),
            ),
            listOf(d20(14), d20(9), d20(3)),
        )

        // When
        val actual = begunOn(fighter, ROADSIDE_IN_ROWS, "start-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead player takes no part and rolls nothing`() {
        // Given
        val dead = aRunAs(SRD_FIGHTER).withPlayer { it.copy(hp = 0, deathSaves = it.deathSaves.copy(failures = 3)) }
        val goblins = listOf(aFreshGoblin(ROADSIDE_GOBLIN_1), aFreshGoblin(ROADSIDE_GOBLIN_2))
        val expected = Begun(
            aStart(
                ROADSIDE_FIGHT, goblins, listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2),
                placed(16, 11, ROADSIDE_GOBLIN_1 to Square(9, 4), ROADSIDE_GOBLIN_2 to Square(9, 6)),
            ),
            listOf(d20(15), d20(4)),
        )

        // When
        val actual = begunOnFaces(dead, ROADSIDE_FIGHT, 15, 4, 12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun joins its monsters to the run and starts round 1 with the first in the order`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val expected = listOf(PLAYER, REARGUARD_GOBLIN, REARGUARD_CHIEF) to (REARGUARD_GOBLIN to 1)

        // When
        val fighting = fighter.fighting(REARGUARD_FIGHT, "start-1")
        val actual = fighting.actors.keys.toList() to (fighting.combat?.current to fighting.combat?.round)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight keeps what the adventure planned for how it may end, and the loot`() {
        // Given
        val plan = Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true)
        val expected = plan to REARGUARD_LOOT

        // When
        val combat = aRunAs(SRD_FIGHTER).let {
            it.after(THE_RULES.startEncounter(REARGUARD_FIGHT, plan, it, seeded("start-3")).events).combat
        }
        val actual = combat?.options to combat?.loot

        // Then
        assertEquals(expected, actual)
    }
}
