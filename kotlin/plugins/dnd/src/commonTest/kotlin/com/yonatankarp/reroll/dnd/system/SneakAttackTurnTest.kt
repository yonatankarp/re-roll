package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Sneak Attack once a turn: dealt on another creature's turn too, as with an Opportunity Attack, and marked until the
// rogue's own next turn begins; and on seeded dice, where its dice come before the weapon's.

private val PLAYER = ActorId.PLAYER

private data class SeededSneak(val events: List<Occurrence<DndEvent>>, val rolls: List<Dice.Roll>)

/** The rogue's shortsword hit on the goblin beside it in [this] fight, on the seed [seed]. */
private fun DndState.seededShortswordHit(seed: String, critical: Boolean, edge: Edge): SeededSneak {
    val dice = seeded(seed)
    val hit = DndFrame.ApplyHit(PLAYER, SHORTSWORD, GOBLIN, critical, edge)
    return SeededSneak(ARENA_RULES.runFrame(hit, this, dice).events, dice.rolls)
}

private fun d6(face: Int) = Dice.Roll(6, face - 1)

class SneakAttackTurnTest {
    @Test
    fun `a hit with advantage on the goblin's turn deals a sneak attack`() {
        // Given
        val fight = aGoblinBesideTheRogue().onTurn(1)
        val expected = Dealt(listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 12, DamageType.Piercing)), listOf(3, 5, 6))

        // When
        val actual = sneakingIn(fight, SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sneak attack dealt on the rogue's turn is spent on the goblin's`() {
        // Given
        val fight = aGoblinBesideTheRogue(aRogue(marks = listOf(SNEAK_ATTACK_MARK))).onTurn(1)
        val expected = Dealt(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Piercing)), listOf(3, 5))

        // When
        val actual = sneakingIn(fight, SHORTSWORD, 3, 5, 6, edge = Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the mark of a sneak attack lasts past the end of the rogue's turn`() {
        // Given
        val dealt = sneakingIn(aGoblinBesideTheRogue(), SHORTSWORD, 3, 5, 6, edge = Edge.Advantage).events
        val hit = aGoblinBesideTheRogue().after(dealt)
        val expected = listOf(SNEAK_ATTACK_MARK, SAVAGE_ATTACKER_MARK)

        // When
        val ended = hit.after(ARENA_RULES.runFrame(DndFrame.EndTurn, hit, noDice()).events)
        val actual = ended.actors.getValue(PLAYER).usedThisTurn

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sneak attack on seed sneak-1 deals what it always has`() {
        // Given: 6 on the Sneak Attack die, then 2 and 2 on the shortsword's
        val expected = SeededSneak(
            listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 11, DamageType.Piercing)),
            listOf(d6(6), d6(2), d6(2)),
        )

        // When
        val actual = aGoblinBesideTheRogue().seededShortswordHit("sneak-1", critical = false, Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three rogue's critical sneak attack on seed sneak-2 rolls its four dice before the weapon's`() {
        // Given: 1, 4, 6 and 1 on the Sneak Attack dice, then the shortsword's two dice twice, 6 and 6, then 6 and 5
        val fight = aGoblinBesideTheRogue(aRogue(A_LEVEL_THREE_ROGUE))
        val expected = SeededSneak(
            listOf(sneakAttackUsed(), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 27, DamageType.Piercing, critical = true)),
            listOf(d6(1), d6(4), d6(6), d6(1), d6(6), d6(6), d6(6), d6(5)),
        )

        // When
        val actual = fight.seededShortswordHit("sneak-2", critical = true, Edge.Advantage)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level three rogue's hit without advantage on seed sneak-3 rolls only the weapon`() {
        // Given
        val fight = aGoblinBesideTheRogue(aRogue(A_LEVEL_THREE_ROGUE))
        val expected = SeededSneak(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 7, DamageType.Piercing)), listOf(d6(4), d6(2)))

        // When
        val actual = fight.seededShortswordHit("sneak-3", critical = false, Edge.None)

        // Then
        assertEquals(expected, actual)
    }
}
