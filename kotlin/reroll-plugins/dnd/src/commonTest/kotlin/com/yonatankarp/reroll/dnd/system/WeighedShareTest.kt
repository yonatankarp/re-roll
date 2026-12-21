package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// How hard a fight presses the party as it starts, and the share of damage the party takes for it: the difficulty's
// own, or less past the most pressure the difficulty allows (story a fifth, normal 0.8, hard 1). The fighter (12 Hit
// Points) on 5,5, an ally with nothing to hand (12) beside it, and goblin warriors (10 each) far off on row 15.

class WeighedShareTest {
    @Test
    fun `the fighter and a full ally against two goblins are pressed under 1`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(4, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = 0.6504065040650406

        // When
        val actual = fight.pressure(JUDGE_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight pressing the party under what normal allows keeps the difficulty's share`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(4, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = null

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter on 2 hit points leaning on a full ally is pressed three and a half times as hard`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 2) to Square(5, 5), anAlly() to Square(4, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = 0.20500000000000007

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter on 2 hit points alone is pressed by its hit points only`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 2) to Square(5, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = 0.11750000000000001

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally down counts for nothing`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly(hp = 0) to Square(4, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = 0.705

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `four goblins on the fighter lower its share`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5),
            *(1..4).map { aGoblin(ActorId("goblin-$it")) to Square(it, 15) }.toTypedArray(),
        )
        val expected = 0.17625

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no foe the fighter is not pressed at all`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = 0.0

        // When
        val actual = fight.pressure(JUDGE_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down and no one else the difficulty's share stands`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(5, 15))
        val expected = null

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down its ally is weighed alone`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), anAlly() to Square(4, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15))
        val expected = 0.13714285714285718

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three goblins on story press the fighter past a fifth`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15),
            aGoblin(GOBLIN_3) to Square(7, 15),
        ).at(Difficulty.Story)
        val expected = 0.07833333333333334

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `three goblins on hard press the fighter past 1`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 15), aGoblin(GOBLIN_2) to Square(6, 15),
            aGoblin(GOBLIN_3) to Square(7, 15),
        ).at(Difficulty.Hard)
        val expected = 0.39166666666666666

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one goblin on story presses the fighter under a fifth`() {
        // Given
        val fight = theFighterFacing(aFarGoblin()).at(Difficulty.Story)
        val expected = null

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight pressing the fighter exactly as hard as normal allows keeps the difficulty's share`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 5) to Square(5, 5), aGoblin() to Square(5, 15))
        val expected = null

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter dealing under 1 a round is weighed as dealing 1`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, exhaustion = 5) to Square(5, 5), aGoblin() to Square(5, 15))
        val expected = 0.5541125541125541

        // When
        val actual = fight.weighedShare(JUDGE_RULEBOOK)?.fraction

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin dealing under 1 a round on story is weighed as dealing 1`() {
        // Given
        val fight = theFighterFacing(aFarGoblin()).at(Difficulty.Story)
        val expected = 0.1637448445959084

        // When
        val actual = fight.pressure(JUDGE_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }
}
