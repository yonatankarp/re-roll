package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Hits on the seeds hit-0 to hit-3: the extra die first, then each damage die in turn, a Critical Hit's twice over, so
// a seed deals what the rules have always dealt on it. hit-2's roll had Advantage and hit-3's was a Critical Hit.

private val PLAYER = ActorId.PLAYER

private data class SeededHit(val events: List<Occurrence<DndEvent>>, val rolls: List<Dice.Roll>)

private fun DndState.seededHit(attacker: ActorId, target: ActorId, seed: String): SeededHit {
    val dice = seeded(seed)
    val action = if (attacker == PLAYER) LONGSWORD else SCIMITAR
    val frame = DndFrame.ApplyHit(
        attacker, action, target, critical = seed == "hit-3", edge = if (seed == "hit-2") Edge.Advantage else Edge.None,
    )
    return SeededHit(ARENA_RULES.runFrame(frame, this, dice).events, dice.rolls)
}

private fun d(sides: Int, face: Int) = Dice.Roll(sides, face - 1)

class HitSeededTest {
    @Test
    fun `the goblin's scimitar on the fighter on each seed`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val seeds = listOf("hit-0", "hit-1", "hit-2", "hit-3")
        val expected = listOf(
            SeededHit(listOf(damagedBy(PLAYER, 7, DamageType.Slashing)), listOf(d(6, 5))),
            SeededHit(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(d(6, 4))),
            SeededHit(listOf(damagedBy(PLAYER, 6, DamageType.Slashing)), listOf(d(4, 3), d(6, 1))),
            SeededHit(listOf(damagedBy(PLAYER, 9, DamageType.Slashing, critical = true)), listOf(d(6, 5), d(6, 2))),
        )

        // When
        val actual = seeds.map { fight.seededHit(GOBLIN, PLAYER, it) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword on a goblin on each seed, savage attacker rolling twice`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 30) to Square(5, 4))
        val seeds = listOf("hit-0", "hit-1", "hit-2", "hit-3")
        val expected = listOf(
            SeededHit(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(d(8, 5), d(8, 7))),
            SeededHit(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(d(8, 2), d(8, 7))),
            SeededHit(listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 10, DamageType.Slashing)), listOf(d(8, 3), d(8, 7))),
            SeededHit(
                listOf(savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 8, DamageType.Slashing, critical = true)),
                listOf(d(8, 1), d(8, 4), d(8, 3), d(8, 1)),
            ),
        )

        // When
        val actual = seeds.map { fight.seededHit(PLAYER, GOBLIN, it) }

        // Then
        assertEquals(expected, actual)
    }
}
