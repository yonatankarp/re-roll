package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Dropping to 0 Hit Points: an enemy is defeated, a party member downed, and a party member whose damage left over
// past its Hit Points and Temporary Hit Points is at least its maximum dies outright. The goblin's Scimitar (1d6 + 2)
// from 5,4, and the fighter's longsword (1d8 + 3) from 5,5 with its Savage Attacker spent where one roll is wanted.

private val PLAYER = ActorId.PLAYER

private fun theFighterWithSavageAttackerSpent() =
    thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK))

private fun theFighterAt(goblinHp: Int) =
    anArena(theFighterWithSavageAttackerSpent() to Square(5, 5), aGoblin(hp = goblinHp) to Square(5, 4))

private fun theGoblinAt(player: Actor) = anArena(aGoblin() to Square(5, 4), player to Square(5, 5))

private fun theAvatarAt(player: Actor) =
    anArena(aGoblin(AVATAR, statBlock = AVATAR_OF_DEATH) to Square(5, 4), player to Square(5, 5))

class HitDroppingTest {
    @Test
    fun `a goblin dropped to 0 is defeated`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 3) to Square(5, 4))
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 6, DamageType.Slashing), defeated(GOBLIN)), listOf(3, 2))

        // When
        val actual = dealtIn(fight, PLAYER, LONGSWORD, GOBLIN, 3, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin taking exactly its hit points is defeated`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Slashing), defeated(GOBLIN)), listOf(3))

        // When
        val actual = dealtIn(theFighterAt(goblinHp = 6), PLAYER, LONGSWORD, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin left with 1 hit point stands`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Slashing)), listOf(3))

        // When
        val actual = dealtIn(theFighterAt(goblinHp = 7), PLAYER, LONGSWORD, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already at 0 is not defeated again`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Slashing)), listOf(3))

        // When
        val actual = dealtIn(theFighterAt(goblinHp = 0), PLAYER, LONGSWORD, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter dropped to 0 is downed`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing), downed(PLAYER)), listOf(4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_FIGHTER, hp = 5)), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter taking exactly its hit points is downed`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing), downed(PLAYER)), listOf(4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_FIGHTER, hp = 6)), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter left with 1 hit point stands`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_FIGHTER, hp = 7)), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard at 1 hit point dies outright of 13 left over past its maximum of 8`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 14, DamageType.Slashing, critical = true, massive = true, failures = 3), defeated(PLAYER)), listOf(6, 6))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_WIZARD, hp = 1)), GOBLIN, SCIMITAR, PLAYER, 6, 6, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points count before what is left over`() {
        // Given: the wizard at 3 with 2 temporary takes 12, 7 left over, under its 8
        val shielded = thePlayer(SRD_WIZARD, hp = 3).copy(tempHp = 2)
        val expected = Dealt(listOf(damagedBy(PLAYER, 12, DamageType.Slashing, critical = true), downed(PLAYER)), listOf(5, 5))

        // When
        val actual = dealtIn(theGoblinAt(shielded), GOBLIN, SCIMITAR, PLAYER, 5, 5, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two types are dealt one after the other, so the second finds the wizard down already`() {
        // Given: the Avatar of Death's 6 Slashing drops the wizard at 1, then 3 Necrotic, 3 left over, under its 8; the
        // wizard is told downed once the hit's last part is dealt
        val expected = Dealt(
            listOf(damagedBy(PLAYER, 6, DamageType.Slashing), damagedBy(PLAYER, 3, DamageType.Necrotic, failures = 1), downed(PLAYER)), listOf(3, 3),
        )

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_WIZARD, hp = 1)), AVATAR, REAPING_SCYTHE, PLAYER, 3, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on the fighter at 0 is damage and a failed death save, nothing told`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing, failures = 1)), listOf(4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_FIGHTER, hp = 0)), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit on the fighter at 0 is critical damage`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 10, DamageType.Slashing, critical = true, failures = 2)), listOf(4, 4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_FIGHTER, hp = 0)), GOBLIN, SCIMITAR, PLAYER, 4, 4, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `damage split by type on the fighter at 0 is short of its maximum each time`() {
        // Given: 11 Slashing and 8 Necrotic, each under the fighter's 12
        val expected = Dealt(listOf(damagedBy(PLAYER, 11, DamageType.Slashing, failures = 1), damagedBy(PLAYER, 8, DamageType.Necrotic, failures = 2)), listOf(8, 8))

        // When
        val actual = dealtIn(theAvatarAt(thePlayer(SRD_FIGHTER, hp = 0)), AVATAR, REAPING_SCYTHE, PLAYER, 8, 8)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points that take the whole hit leave the fighter standing`() {
        // Given
        val shielded = thePlayer(SRD_FIGHTER).copy(tempHp = 5)
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(4))

        // When
        val actual = dealtIn(theGoblinAt(shielded), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `left over exactly the maximum kills outright`() {
        // Given: the wizard at 1 takes 9, 8 left over, its maximum
        val expected = Dealt(listOf(damagedBy(PLAYER, 9, DamageType.Slashing, critical = true, massive = true, failures = 3), defeated(PLAYER)), listOf(3, 4))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_WIZARD, hp = 1)), GOBLIN, SCIMITAR, PLAYER, 3, 4, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `left over 1 short of the maximum only downs`() {
        // Given: the wizard at 1 takes 8, 7 left over
        val expected = Dealt(listOf(damagedBy(PLAYER, 8, DamageType.Slashing, critical = true), downed(PLAYER)), listOf(3, 3))

        // When
        val actual = dealtIn(theGoblinAt(thePlayer(SRD_WIZARD, hp = 1)), GOBLIN, SCIMITAR, PLAYER, 3, 3, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an enemy taking far past its maximum is defeated, not killed outright`() {
        // Given: a goblin at 1 takes 11
        val expected = Dealt(listOf(damagedBy(GOBLIN, 11, DamageType.Slashing), defeated(GOBLIN)), listOf(8))

        // When
        val actual = dealtIn(theFighterAt(goblinHp = 1), PLAYER, LONGSWORD, GOBLIN, 8)

        // Then
        assertEquals(expected, actual)
    }
}
