package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Attack rolls on the seeds attack-0 to attack-5: one d20 without an edge and two with one, drawn in that order, so
// each seed gives the roll the rules have always given it.

private val PLAYER = ActorId.PLAYER

/** What an attack roll on seeded dice came to: what happened, and every die rolled for it. */
private data class Seeded(val events: List<Occurrence<DndEvent>>, val rolls: List<Dice.Roll>)

private fun seededAttack(
    state: DndState,
    attacker: ActorId,
    action: KnownAction.Id,
    target: ActorId,
    seed: String,
): Seeded {
    val dice = seeded(seed)
    val result = ARENA_RULES.runFrame(DndFrame.AttackRoll(attacker, action, target), state, dice)
    return Seeded(result.events, dice.rolls)
}

/** What the seed gives: the d20 that counted, the total, what came of it, and every d20 as it fell. */
private class Row(val seed: String, val natural: Int, val total: Int, val outcome: AttackOutcome, val setAside: Int?, vararg val rolls: Int)

class AttackRollSeededTest {
    @Test
    fun `the goblin's scimitar at the fighter rolls one d20 on each seed`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val table = listOf(
            Row("attack-0", 6, 10, A_MISS, null, 6),
            Row("attack-1", 15, 19, A_HIT, null, 15),
            Row("attack-2", 11, 15, A_MISS, null, 11),
            Row("attack-3", 1, 5, A_MISS, null, 1),
            Row("attack-4", 11, 15, A_MISS, null, 11),
            Row("attack-5", 19, 23, A_HIT, null, 19),
        )
        val expected = table.map {
            Seeded(listOf(reported(GOBLIN, SCIMITAR, it.natural, it.total, PLAYER, 19, it.outcome)), it.rolls.map(::d20))
        }

        // When
        val actual = table.map { seededAttack(fight, GOBLIN, SCIMITAR, PLAYER, it.seed) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter at a prone goblin beside it rolls two d20s on each seed and keeps the higher`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = GOBLIN)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), prone to Square(5, 4))
        val table = listOf(
            Row("attack-0", 8, 13, A_MISS, 6, 6, 8),
            Row("attack-1", 15, 20, A_HIT, 9, 15, 9),
            Row("attack-2", 14, 19, A_HIT, 11, 11, 14),
            Row("attack-3", 18, 23, A_HIT, 1, 1, 18),
            Row("attack-4", 19, 24, A_HIT, 11, 11, 19),
            Row("attack-5", 19, 24, A_HIT, 18, 19, 18),
        )
        val expected = table.map {
            Seeded(listOf(reported(PLAYER, LONGSWORD, it.natural, it.total, GOBLIN, 15, it.outcome, it.setAside)), it.rolls.map(::d20))
        }

        // When
        val actual = table.map { seededAttack(fight, PLAYER, LONGSWORD, GOBLIN, it.seed) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the poisoned rogue's shot rolls two d20s on each seed and keeps the lower`() {
        // Given
        val poisoned = thePlayer(SRD_ROGUE, effects = listOf(given(Condition.Poisoned, by = PLAYER)))
        val fight = anArena(poisoned to Square(5, 10), aGoblin() to Square(5, 4))
        val table = listOf(
            Row("attack-0", 6, 11, A_MISS, 8, 6, 8),
            Row("attack-1", 9, 14, A_MISS, 15, 15, 9),
            Row("attack-2", 11, 16, A_HIT, 14, 11, 14),
            Row("attack-3", 1, 6, A_MISS, 18, 1, 18),
            Row("attack-4", 11, 16, A_HIT, 19, 11, 19),
            Row("attack-5", 18, 23, A_HIT, 19, 19, 18),
        )
        val expected = table.map {
            Seeded(listOf(reported(PLAYER, SHORTBOW, it.natural, it.total, GOBLIN, 15, it.outcome, it.setAside)), it.rolls.map(::d20))
        }

        // When
        val actual = table.map { seededAttack(fight, PLAYER, SHORTBOW, GOBLIN, it.seed) }

        // Then
        assertEquals(expected, actual)
    }
}
