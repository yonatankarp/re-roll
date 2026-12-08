package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A hit is handed on to be dealt, at whoever the attack went to and with the edge the roll kept, and then whether the
// fight is over is asked. The fighter (longsword +5) on 5,5 and a goblin warrior beside it on 5,4.

private val PLAYER = ActorId.PLAYER

private fun DndState.rolledNext(vararg faces: Int) =
    ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, GOBLIN), this, ScriptedDice(faces.toList())).next

class HitHandedOnTest {
    @Test
    fun `a hit is dealt next, with no edge`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None)))

        // When
        val actual = fight.rolledNext(15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit after a re-aim is dealt to the creature it went to, with the advantage it had`() {
        // Given: the goblin aimed at is down; the other beside it is prone
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4),
            aGoblin(GOBLIN_2, effects = listOf(given(Condition.Prone, by = GOBLIN_2))) to Square(6, 4),
        )
        val expected = listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN_2, critical = false, edge = Edge.Advantage)))

        // When
        val actual = fight.rolledNext(3, 15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit whose advantage and disadvantage cancelled is dealt with no edge`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Poisoned, by = PLAYER))) to Square(5, 5),
            aGoblin(effects = listOf(given(Condition.Prone, by = GOBLIN))) to Square(5, 4),
        )
        val expected = listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None)))

        // When
        val actual = fight.rolledNext(15)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit with disadvantage is dealt with disadvantage`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Poisoned, by = PLAYER))) to Square(5, 5),
            aGoblin() to Square(5, 4),
        )
        val expected =
            listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.Disadvantage)))

        // When
        val actual = fight.rolledNext(15, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit is dealt as one`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(Next.Run(DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = true, edge = Edge.None)))

        // When
        val actual = fight.rolledNext(20)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once a hit is dealt, the longsword's mastery follows with the damage dealt, then whether the fight is over`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 30) to Square(5, 4))
        val expected = listOf(
            Next.Run(DndFrame.MasteryHit(PLAYER, LONGSWORD, GOBLIN, 8)), Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = ARENA_RULES.runFrame(
            DndFrame.ApplyHit(PLAYER, LONGSWORD, GOBLIN, critical = false, edge = Edge.None), fight, ScriptedDice(listOf(3, 5)),
        ).next

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last goblin dropped by an attack ends the fight, and the check queued after the attack does nothing`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 3) to Square(5, 4))
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(PLAYER, com.yonatankarp.reroll.dnd.state.Actor.Budget.Part.Action)),
            reported(PLAYER, LONGSWORD, 12, 17, GOBLIN, 15, A_HIT), savageAttackerUsed(PLAYER), damagedBy(GOBLIN, 6, DamageType.Slashing),
            defeated(GOBLIN), Occurrence.Told(NarrativeEvent.EncounterEnded(A_FIGHT, Encounter.Outcome.Victory)),
            Occurrence.Own(DndEvent.CombatEnded),
        )

        // When
        val actual = fight.playedThrough(TurnChoice.Use(LONGSWORD, GOBLIN, TurnChoice.Use.Looks.Hurt(com.yonatankarp.reroll.dnd.health.Wounds.Bloodied)), ScriptedDice(listOf(12, 3, 2)))

        // Then
        assertEquals(expected, actual)
    }
}

/** What [choice] on [this] fight's turn comes to as the engine plays it, every frame it gives run in turn. */
private fun DndState.playedThrough(choice: TurnChoice, dice: Dice): List<Occurrence<DndEvent>> {
    val frames = ArrayDeque<DndFrame>(listOf(DndFrame.TakeAction(PLAYER, choice)))
    var now = this
    val events = mutableListOf<Occurrence<DndEvent>>()
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { next ->
            when (next) {
                is Next.Run -> frames.addFirst(next.frame)
                is Next.Ask -> error("Asked ${next.decision.id}")
            }
        }
    }
    return events
}
