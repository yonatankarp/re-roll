package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// The rogue's Sneak Attack on a hit it rolled with Advantage or without: its d6s rolled first and added to the first
// damage, twice over on a Critical Hit, as many as the rogue's level gives, once a turn. The rogue's shortsword deals
// 1d6 + 3, rolled twice by Savage Attacker once a turn, at a goblin beside it.

private val PLAYER = ActorId.PLAYER

class SneakAttackTest {
    @Test
    fun `a hit with advantage rolls a sneak attack die first and adds it`() {
        // Given: 3 on the Sneak Attack die, then 5 and 6 on the shortsword's die, the higher kept
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit without advantage and with no ally about deals no sneak attack`() {
        // Given: the rogue beside its target is not its own ally
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with disadvantage deals no sneak attack`() {
        // Given
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6, edge = Edge.Disadvantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit rolls the sneak attack die twice over`() {
        // Given: 3 and 5 on the Sneak Attack dice, then the shortsword's two dice twice, 6 and 2, then 1 and 4
        val expected = Dealt(
            listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 19, DamageType.Piercing, critical = true)),
            listOf(3, 5, 6, 2, 1, 4),
        )

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6, 2, 1, 4, critical = true, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sneak attack already dealt this turn adds nothing`() {
        // Given
        val rogue = aRogue(marks = listOf(SNEAK_ATTACK_MARK))
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(rogue), SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sneak attack is dealt once savage attacker is spent`() {
        // Given
        val rogue = aRogue(marks = listOf(SAVAGE_ATTACKER_MARK))
        val expected = Dealt(listOf(sneakAttackUsed(), damagedBy(GOBLIN, 11, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(rogue), SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level two rogue still rolls one sneak attack die`() {
        // Given
        val rogue = aRogue(A_LEVEL_TWO_ROGUE)
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(rogue), SHORTSWORD, 3, 5, 6, 2, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three rogue rolls two sneak attack dice`() {
        // Given: 3 and 5 on the Sneak Attack dice, then 6 and 2 on the shortsword's
        val rogue = aRogue(A_LEVEL_THREE_ROGUE)
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 17, DamageType.Piercing)), listOf(3, 5, 6, 2))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(rogue), SHORTSWORD, 3, 5, 6, 2, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three rogue's critical hit rolls four sneak attack dice`() {
        // Given
        val rogue = aRogue(A_LEVEL_THREE_ROGUE)
        val expected = Dealt(
            listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 27, DamageType.Piercing, critical = true)),
            listOf(3, 5, 6, 2, 1, 4, 2, 6),
        )

        // When
        val actual = sneakingIn(
            aGoblinBesideTheRogue(rogue), SHORTSWORD, 3, 5, 6, 2, 1, 4, 2, 6, critical = true, edge = Edge.Advantage,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with one rogue level rolls a sneak attack die with a shortsword`() {
        // Given: the shortsword takes the fighter's Strength, +3
        val fighter = aRogue(A_FIGHTER_WITH_A_ROGUE_LEVEL)
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

        // When
        val actual = sneakingIn(aGoblinBesideTheRogue(fighter), SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's hit with advantage on the rogue keeps its own d4`() {
        // Given: 3 on the d4, 5 on the scimitar's d6, and 2: 10 drops the rogue's 10 Hit Points
        val fight = aGoblinBesideTheRogue().onTurn(1)
        val expected = Dealt(listOf(damagedBy(PLAYER, 10, DamageType.Slashing), downed(PLAYER)), listOf(3, 5))

        // When
        val actual = dealtIn(fight, GOBLIN, SCIMITAR, PLAYER, 3, 5, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }
}
