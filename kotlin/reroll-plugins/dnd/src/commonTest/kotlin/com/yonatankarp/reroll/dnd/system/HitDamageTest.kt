package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a hit rolls: its damage dice, all of them twice over on a Critical Hit, a goblin warrior's 1d4 more when it
// rolled with Advantage, and Savage Attacker's second roll of a weapon's damage once a turn. A goblin warrior (Scimitar
// 1d6 + 2) beside the player on 5,4 and 5,5, the goblin at 30 Hit Points where the player strikes it.

private val PLAYER = ActorId.PLAYER

private fun theGoblinBesideThe(pregen: com.yonatankarp.reroll.dnd.character.Pregen) =
    anArena(aGoblin() to Square(5, 4), thePlayer(pregen) to Square(5, 5))

private fun aSturdyGoblinBeside(player: Actor) = anArena(player to Square(5, 5), aGoblin(hp = 30) to Square(5, 4))

class HitDamageTest {
    @Test
    fun `the goblin's scimitar deals its die and its 2`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(4))

        // When
        val actual = dealtIn(theGoblinBesideThe(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit rolls the dice twice over but adds the bonus once`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 9, DamageType.Slashing, critical = true)), listOf(4, 3))

        // When
        val actual = dealtIn(theGoblinBesideThe(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 4, 3, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's hit with advantage adds a d4, rolled first`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 8, DamageType.Slashing)), listOf(2, 4))

        // When
        val actual = dealtIn(theGoblinBesideThe(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 2, 4, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's critical hit with advantage rolls the d4 twice too`() {
        // Given: 2 and 3 on the d4s, 4 and 5 on the d6s, and 2: 16 drops the fighter's 12 Hit Points
        val expected = Dealt(listOf(damagedBy(PLAYER, 16, DamageType.Slashing, critical = true), downed(PLAYER)), listOf(2, 3, 4, 5))

        // When
        val actual = dealtIn(
            theGoblinBesideThe(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 2, 3, 4, 5, critical = true,
            edge = Edge.Advantage,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's hit with disadvantage adds nothing`() {
        // Given
        val expected = Dealt(listOf(damagedBy(PLAYER, 4, DamageType.Slashing)), listOf(2))

        // When
        val actual = dealtIn(theGoblinBesideThe(SRD_FIGHTER), GOBLIN, SCIMITAR, PLAYER, 2, edge = Edge.Disadvantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's shot with advantage adds the d4 too`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 10))
        val expected = Dealt(listOf(damagedBy(PLAYER, 8, DamageType.Piercing)), listOf(2, 4))

        // When
        val actual = dealtIn(fight, GOBLIN, GOBLIN_SHORTBOW, PLAYER, 2, 4, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin chief's hit with advantage adds nothing`() {
        // Given
        val chief = fighter(REARGUARD_CHIEF, Actor.Side.Enemy, hp = 15, statBlock = GOBLIN_CHIEF)
        val fight = anArena(chief to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Dealt(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(4))

        // When
        val actual = dealtIn(fight, REARGUARD_CHIEF, SCIMITAR, PLAYER, 4, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker rolls the fighter's longsword twice and keeps the higher, once a turn`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Slashing)), listOf(3, 5))

        // When
        val actual = dealtIn(aSturdyGoblinBeside(thePlayer(SRD_FIGHTER)), PLAYER, LONGSWORD, GOBLIN, 3, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker keeps the first roll when it is the higher`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(7, 2))

        // When
        val actual = dealtIn(aSturdyGoblinBeside(thePlayer(SRD_FIGHTER)), PLAYER, LONGSWORD, GOBLIN, 7, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker on a critical hit rolls both dice twice and keeps the higher pair`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 11, DamageType.Slashing, critical = true)), listOf(3, 5, 1, 2))

        // When
        val actual =
            dealtIn(aSturdyGoblinBeside(thePlayer(SRD_FIGHTER)), PLAYER, LONGSWORD, GOBLIN, 3, 5, 1, 2, critical = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike leaves savage attacker to the longsword hit after it, as after an action surge`() {
        // Given
        val fight = aSturdyGoblinBeside(thePlayer(SRD_FIGHTER))
        val punched = fight.after(dealtIn(fight, PLAYER, UNARMED_STRIKE, GOBLIN).events)
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(2, 7))

        // When
        val actual = dealtIn(punched, PLAYER, LONGSWORD, GOBLIN, 2, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once savage attacker is used this turn the longsword rolls once`() {
        // Given
        val used = thePlayer(SRD_FIGHTER).copy(usedThisTurn = listOf(SAVAGE_ATTACKER_MARK))
        val expected = Dealt(listOf(damagedBy(GOBLIN, 6, DamageType.Slashing)), listOf(3))

        // When
        val actual = dealtIn(aSturdyGoblinBeside(used), PLAYER, LONGSWORD, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `savage attacker rolls a shot twice too`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 10), aGoblin(hp = 30) to Square(5, 4))
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 6, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = dealtIn(fight, PLAYER, SHORTBOW, GOBLIN, 3, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike, no weapon, leaves savage attacker unspent`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 4, DamageType.Bludgeoning)), emptyList())

        // When
        val actual = dealtIn(aSturdyGoblinBeside(thePlayer(SRD_FIGHTER)), PLAYER, UNARMED_STRIKE, GOBLIN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's savage attacker rolls its shortsword twice`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = dealtIn(aSturdyGoblinBeside(thePlayer(SRD_ROGUE)), PLAYER, SHORTSWORD, GOBLIN, 3, 5)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric's mace rolls once, with no savage attacker`() {
        // Given
        val expected = Dealt(listOf(damagedBy(GOBLIN, 4, DamageType.Bludgeoning)), listOf(3))

        // When
        val actual = dealtIn(aSturdyGoblinBeside(thePlayer(SRD_CLERIC)), PLAYER, MACE, GOBLIN, 3)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire bolt deals its d10 with nothing added`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 10), aGoblin(hp = 30) to Square(5, 4))
        val expected = Dealt(listOf(damagedBy(GOBLIN, 7, DamageType.Fire)), listOf(7))

        // When
        val actual = dealtIn(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 7)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fire bolt's critical hit rolls two d10s`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD) to Square(5, 10), aGoblin(hp = 30) to Square(5, 4))
        val expected = Dealt(listOf(damagedBy(GOBLIN, 12, DamageType.Fire, critical = true)), listOf(7, 5))

        // When
        val actual = dealtIn(fight, PLAYER, CAST_FIRE_BOLT, GOBLIN, 7, 5, critical = true)

        // Then
        assertEquals(expected, actual)
    }
}
