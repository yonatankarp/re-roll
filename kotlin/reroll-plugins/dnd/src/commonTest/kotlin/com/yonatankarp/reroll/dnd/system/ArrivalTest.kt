package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Monsters a fight keeps for a later round come into it as that round begins, and the fight is neither won nor given
// up while any are still to come. The player, the fighter, stands on 5,5; a goblin warrior on 5,1 has the last turn
// of round 1 unless a test says otherwise.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("goblin-1")
private val LATER = ActorId("goblin-2")

/** [LATER], a goblin warrior, kept for [round] on [at]. */
private fun keptFor(round: Int, at: Square? = Square(9, 1)) =
    FightPlan(listOf(FightPlan.Arrival(Arrives.Round(round), LATER, Monster.Id(GOBLIN_WARRIOR), at)), emptyMap(), emptyList())

/** The player and [goblin] on 5,1, the goblin's turn, with [plan]. */
private fun theGoblinsTurn(plan: FightPlan, goblin: Actor = aGoblin(FIRST)) =
    anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), goblin to Square(5, 1), index = 1, plan = plan)

/** What the rules' own steps did as [first] ran in [state], every frame it gives after it, until the turn passed. */
private fun ran(state: DndState, first: DndFrame): Pair<List<DndEvent>, DndState> {
    var now = state
    val events = mutableListOf<DndEvent>()
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, noDice())
        events += result.events.mapNotNull { (it as? Occurrence.Own)?.event }
        now = now.after(result.events)
        if (DndEvent.TurnAdvanced in events) break
        result.next.reversed().forEach { if (it is Next.Run) frames.addFirst(it.frame) }
    }
    return events to now
}

private fun checked(state: DndState) = ARENA_RULES.runFrame(DndFrame.CheckCombatEnd, state, noDice()).events

class ArrivalTest {
    @Test
    fun `a goblin kept for round 2 arrives as it begins, fresh on its square and last in the order`() {
        // Given
        val fight = theGoblinsTurn(keptFor(2))
        val expected = Triple(
            listOf(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)))),
            listOf(PLAYER, FIRST, LATER),
            Square(9, 1),
        )

        // When
        val (events, after) = ran(fight, DndFrame.EndTurn)
        val actual = Triple(
            events.filterIsInstance<DndEvent.MonstersArrived>(), after.combat?.order, after.combat?.placement?.positions?.get(LATER),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for round 3 has not arrived as round 2 begins`() {
        // Given
        val fight = theGoblinsTurn(keptFor(3))
        val expected = emptyList<DndEvent.MonstersArrived>() to listOf(LATER)

        // When
        val (events, after) = ran(fight, DndFrame.EndTurn)
        val actual = events.filterIsInstance<DndEvent.MonstersArrived>() to after.combat?.plan?.arrivals?.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin arriving where someone stands takes the open square nearest it`() {
        // Given
        val fight = theGoblinsTurn(keptFor(2, at = Square(5, 1)))
        val expected = Square(4, 0)

        // When
        val actual = ran(fight, DndFrame.EndTurn).second.combat?.placement?.positions?.get(LATER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is not won with every goblin down while one is still to arrive`() {
        // Given
        val fight = theGoblinsTurn(keptFor(2), goblin = aGoblin(FIRST, hp = 0))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party takes its turn with no foe on the map while one is still to arrive`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), plan = keptFor(2))
        val expected = emptyList<Occurrence<DndEvent>>() to PLAYER

        // When
        val actual = checked(fight) to ARENA_RULES.nextDecision(fight)?.actor

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party all down loses with no foe on the map but one still to arrive`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), plan = keptFor(2))
        val expected = listOf(Occurrence.Told(NarrativeEvent.PartyDefeated))

        // When
        val actual = checked(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight calm for many rounds with every foe down goes on until a goblin kept for round 12 arrives`() {
        // Given
        var fight = theGoblinsTurn(keptFor(12), goblin = aGoblin(FIRST, hp = 0))
        val expected = 12

        // When
        var arrivedIn: Int? = null
        repeat(MAX_TURNS) {
            if (arrivedIn != null || fight.combat == null) return@repeat
            val (events, after) = ran(fight, DndFrame.EndTurn)
            if (events.any { it is DndEvent.MonstersArrived }) arrivedIn = after.combat?.round
            fight = after
        }
        val actual = arrivedIn

        // Then
        assertEquals(expected, actual)
    }
}

private const val MAX_TURNS = 40
