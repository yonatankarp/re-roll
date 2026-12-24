package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Which misses Potent Cantrip deals half of: an Evoker's cantrip only, not a wizard's without it, a weapon's or a
// levelled spell's; and for the player with Heroic Inspiration, a miss kept after the offer to reroll deals it too,
// as a reroll that misses again does.

private val PLAYER = ActorId.PLAYER
private val NOTHING_FOLLOWS = emptyList<Next<DndFrame, DndResume>>()

/** What follows the attack roll of [frame] in [fight] on a natural 2, which misses the goblin. */
private fun followingAMiss(fight: DndState, frame: DndFrame.AttackRoll) =
    ARENA_RULES.runFrame(frame, fight, ScriptedDice(listOf(2))).next

class PotentCantripWhichMissesTest {
    @Test
    fun `a wizard without the evoker's feature misses with fire bolt and nothing follows`() {
        // Given
        val expected = NOTHING_FOLLOWS

        // When
        val actual = followingAMiss(facingAGoblin(aWizard(3)), DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an evoker's dagger that misses deals nothing`() {
        // Given
        val fight = anArena(anEvoker() to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = NOTHING_FOLLOWS

        // When
        val actual = followingAMiss(fight, DndFrame.AttackRoll(PLAYER, DAGGER, GOBLIN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an evoker's guiding bolt from a slot that misses deals nothing`() {
        // Given
        val expected = NOTHING_FOLLOWS

        // When
        val actual = followingAMiss(
            facingAGoblin(aClericTurnedEvoker()), DndFrame.AttackRoll(PLAYER, CAST_GUIDING_BOLT, GOBLIN, slot = Spell.Level.of(1)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired evoker's miss is asked about before anything is dealt`() {
        // Given
        val fight = facingAGoblin(anEvoker(inspired = true))
        val expected = emptyList<Next.Run<DndFrame>>()

        // When
        val actual = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, CAST_FIRE_BOLT, GOBLIN), fight, ScriptedDice(listOf(2)))
            .next.filterIsInstance<Next.Run<DndFrame>>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired evoker who keeps the miss still deals half`() {
        // Given
        val fight = facingAGoblin(anEvoker(inspired = true))
        val expected = listOf(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false, type = DamageType.Fire))

        // When
        val actual = fight.played(DndFrame.KeepTheMiss(PLAYER, CAST_FIRE_BOLT, GOBLIN), 7).events
            .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an inspired evoker whose reroll misses again deals half`() {
        // Given
        val fight = facingAGoblin(anEvoker(inspired = true))
        val expected = listOf(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false, type = DamageType.Fire))

        // When
        val actual = fight.played(DndFrame.Reroll(PLAYER, CAST_FIRE_BOLT, GOBLIN), 3, 7).events
            .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.Damaged>()

        // Then
        assertEquals(expected, actual)
    }
}
