package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The damage a round a creature is likely to deal with its best action: the chance to hit times the average damage as
// the target takes it, a twentieth more for Critical Hits, a foe's scaled to the party's share. The fighter (longsword
// +5, 1d8+3; shortbow +3, 1d6+1; unarmed strike +5, 4; Savage Attacker counting the higher of two rolls of a weapon's
// first damage) on 5,5 and a goblin warrior far off on 5,15, at Normal.

private val PLAYER = ActorId.PLAYER
private const val UNARMED = 2.3100000000000005
private const val SAVAGE_SHOT = 2.585625

class ThreatDamageTest {
    @Test
    fun `the fighter's best is its longsword, the first of its actions`() {
        // Given
        val fight = theFighterFacing(aFarGoblin())
        val expected = 5.089218750000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin resisting slashing the fighter's best is its shortbow, savage attacker lifting it over the unarmed strike`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("slash-resistant")) to Square(5, 15))
        val expected = SAVAGE_SHOT

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin immune to slashing a fighter with only its longsword is best with its unarmed strike, the last of its actions`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER).copy(inventory = Actor.Inventory(listOf(srdItem("longsword")), emptyList()))
        val fight = anArena(fighter to Square(5, 5), aGoblin(statBlock = testMonster("slash-immune")) to Square(5, 15))
        val expected = UNARMED

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin immune to slashing the fighter's best is its shortbow, savage attacker lifting it over the unarmed strike`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("slash-immune")) to Square(5, 15))
        val expected = SAVAGE_SHOT

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter that used savage attacker this turn is likely to deal one roll of its longsword`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SavageDamage.used))
        val fight = anArena(fighter to Square(5, 5), aFarGoblin())
        val expected = 4.331250000000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin vulnerable to slashing takes double from the longsword`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("slash-vulnerable")) to Square(5, 15))
        val expected = 10.178437500000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin both resisting and vulnerable takes the halved damage doubled`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("resist-and-vulnerable")) to Square(5, 15))
        val expected = 4.620000000000001

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a petrified goblin is likely to be hit with advantage for half the damage, rounded down`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(given(Condition.Petrified, by = PLAYER)))
        val expected = 3.3495000000000004

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's extra 1d4 on a petrified fighter is not halved`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), effects = listOf(given(Condition.Petrified, by = GOBLIN)))
        val expected = 2.4097500000000003

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each part of a goblin's damage counts on its own and never below 0`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("weak")) to Square(5, 15))
        val expected = 1.1025

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of a goblin's three attacks, the one in the middle that steps beside a prone fighter is its best`() {
        // Given
        val spear = aGoblin(statBlock = testMonster("spear"))
        val fight = theFighterFacing(spear to Square(5, 15), effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val expected = 4.284000000000001

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a biter's multiattack counts both its bites`() {
        // Given
        val fight = theFighterFacing(aGoblin(statBlock = testMonster("biter")) to Square(5, 15))
        val expected = 3.4650000000000003

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter at two levels of exhaustion hits 4 less often in twenty`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, exhaustion = 2) to Square(5, 5), aFarGoblin())
        val expected = 3.23859375

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at two levels of exhaustion hits the fighter only on a 19 or 20`() {
        // Given
        val fight = theFighterFacing(aGoblin(exhaustion = 2) to Square(5, 15))
        val expected = 0.5775

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's best is its guiding bolt`() {
        // Given
        val fight = anArena(thePlayer(SRD_CLERIC) to Square(5, 5), aFarGoblin())
        val expected = 8.085

        // When
        val actual = fight.threatOf()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally with nothing to hand has only its unarmed strike`() {
        // Given
        val fight = theFighterFacing(aFarGoblin(), anAlly() to Square(4, 5))
        val expected = UNARMED

        // When
        val actual = fight.threatOf(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin deals the share of the fight it was weighed at`() {
        // Given
        val fight = theFighterFacing(aFarGoblin()).weighedAt(PartyShare.of(0.5))
        val expected = 0.8662500000000001

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin deals a third on story`() {
        // Given
        val fight = theFighterFacing(aFarGoblin()).at(Difficulty.Story)
        val expected = 0.5775

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin deals half again on hard`() {
        // Given
        val fight = theFighterFacing(aFarGoblin()).at(Difficulty.Hard)
        val expected = 2.5987500000000003

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at four levels of exhaustion still hits the fighter one time in twenty`() {
        // Given
        val fight = theFighterFacing(aGoblin(exhaustion = 4) to Square(5, 15))
        val expected = 0.28875

        // When
        val actual = fight.threatOf(GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the avatar of death, 30 to hit, still misses the fighter one time in twenty with each of its two scythes`() {
        // Given
        val fight = theFighterFacing(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 15))
        val expected = 23.94

        // When
        val actual = fight.threatOf(AVATAR)

        // Then
        assertEquals(expected, actual)
    }
}
