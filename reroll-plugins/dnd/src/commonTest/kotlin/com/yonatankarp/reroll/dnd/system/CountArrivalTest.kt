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
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A monster kept for an Initiative count of a round comes into the fight as the turn passes over that count: ahead of
// the first in the order who rolled below it, or last in the round when none of those takes a turn in it, and the turn
// passes to it. The player, the fighter, on 5,5, then a goblin warrior on 5,1 and another on 6,1 are the order; the
// second goblin rolled below the count unless a test says otherwise.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("goblin-1")
private val SECOND = ActorId("goblin-2")
private val LATER = ActorId("goblin-3")
private val LAST = ActorId("goblin-4")
private val LATEST = ActorId("goblin-5")
private val LATE = ActorId("goblin-6")

/** [LATER], a goblin warrior, kept for an Initiative count of [round], ahead of those of [behind], on 9,1. */
private fun keptForTheCount(round: Int = 2, behind: Set<ActorId> = setOf(SECOND), count: Int = 10) = FightPlan(
    listOf(FightPlan.Arrival(Arrives.Count(round, count), LATER, Monster.Id(GOBLIN_WARRIOR), Square(9, 1), behind)),
    emptyMap(),
    emptyList(),
)

/** The fight of the player and the two goblins, in [round], on [whose] turn, under [plan]. */
private fun theFight(plan: FightPlan, round: Int, whose: ActorId, second: Int = 10): DndState {
    val fight = anArena(
        thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(FIRST) to Square(5, 1), aGoblin(SECOND, hp = second) to Square(6, 1),
        plan = plan,
    )
    val combat = checkNotNull(fight.combat)
    return DndState(fight.actors.values.toList(), fight.gold, fight.difficulty, combat.at(combat.order.indexOf(whose), round))
}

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

/** The arrivals the turn's end brought, the order after it, the round and whose turn it is. */
private fun passed(state: DndState): Pair<List<DndEvent.MonstersArrived>, Triple<List<ActorId>?, Int?, ActorId?>> {
    val (events, after) = ran(state, DndFrame.EndTurn)
    val combat = after.combat
    return events.filterIsInstance<DndEvent.MonstersArrived>() to Triple(combat?.order, combat?.round, combat?.current)
}

class CountArrivalTest {
    @Test
    fun `a goblin kept for a count of round 2 comes in ahead of the first who rolled below it and takes the turn`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 2, whose = FIRST)
        val expected = listOf(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)), SECOND)) to
            Triple(listOf(PLAYER, FIRST, LATER, SECOND), 2, LATER)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins kept for counts that come up at once come in the higher count first`() {
        // Given
        val plan = FightPlan(
            listOf(
                FightPlan.Arrival(Arrives.Count(2, 8), LAST, Monster.Id(GOBLIN_WARRIOR), Square(9, 2), setOf(SECOND)),
                FightPlan.Arrival(Arrives.Count(2, 10), LATER, Monster.Id(GOBLIN_WARRIOR), Square(9, 1), setOf(SECOND)),
            ),
            emptyMap(),
            emptyList(),
        )
        val expected = Triple(listOf(PLAYER, FIRST, LATER, LAST, SECOND), 2, LATER)

        // When
        val actual = passed(theFight(plan, round = 2, whose = FIRST)).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for a count of round 2 has not come in while the turn passes to one who rolled the count or more`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 2, whose = PLAYER)
        val expected = emptyList<DndEvent.MonstersArrived>() to Triple(listOf(PLAYER, FIRST, SECOND), 2, FIRST)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for a count of round 2 has not come in as the count comes up in round 1`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 1, whose = FIRST)
        val expected = emptyList<DndEvent.MonstersArrived>() to Triple(listOf(PLAYER, FIRST, SECOND), 1, SECOND)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for a count below everyone's comes in last in its round, not as the next begins`() {
        // Given
        val fight = theFight(keptForTheCount(behind = emptySet(), count = 0), round = 2, whose = SECOND)
        val expected = listOf(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)))) to
            Triple(listOf(PLAYER, FIRST, SECOND, LATER), 2, LATER)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for a count above everyone's comes in first as its round begins`() {
        // Given
        val fight = theFight(keptForTheCount(behind = setOf(PLAYER, FIRST, SECOND), count = 30), round = 1, whose = SECOND)
        val expected = listOf(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)), PLAYER)) to
            Triple(listOf(LATER, PLAYER, FIRST, SECOND), 2, LATER)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the only one below its count dead, a goblin kept for the count comes in last in its round`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 2, whose = FIRST, second = 0)
        val expected = listOf(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)))) to
            Triple(listOf(PLAYER, FIRST, SECOND, LATER), 2, LATER)

        // When
        val actual = passed(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin come in at its count takes its turn at the count again the next round`() {
        // Given
        val arrived = ran(theFight(keptForTheCount(), round = 2, whose = FIRST), DndFrame.EndTurn).second
        val expected = Triple(listOf(PLAYER, FIRST, LATER, SECOND), 3, LATER)

        // When
        val next = (1..4).fold(arrived) { state, _ -> ran(state, DndFrame.EndTurn).second }
        val actual = Triple(next.combat?.order, next.combat?.round, next.combat?.current)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight calm for many rounds with every foe down goes on until a goblin kept for a count of round 12 comes in`() {
        // Given
        var fight = theFight(keptForTheCount(round = 12), round = 1, whose = FIRST)
        fight = DndState(
            fight.actors.values.map { if (it.side == Actor.Side.Party) it else it.copy(hp = 0) }, fight.gold, fight.difficulty, fight.combat,
        )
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

    @Test
    fun `two in the order trading places trade them among those a goblin kept for a count comes in ahead of`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 1, whose = PLAYER)
        val expected = setOf(FIRST)

        // When
        val actual = fight.apply(DndEvent.InitiativeSwapped(FIRST, SECOND)).combat?.plan?.arrivals?.single()?.behind

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin due last in round 2 comes in before one due first in round 3 as the same turn passes`() {
        // Given
        val plan = FightPlan(
            listOf(
                FightPlan.Arrival(Arrives.Count(2, 0), LATER, Monster.Id(GOBLIN_WARRIOR), Square(9, 1)),
                FightPlan.Arrival(Arrives.Count(3, 99), LAST, Monster.Id(GOBLIN_WARRIOR), Square(9, 2), setOf(PLAYER, FIRST, SECOND)),
            ),
            emptyMap(),
            emptyList(),
        )
        val fight = theFight(plan, round = 2, whose = SECOND)
        val expected = Triple(listOf(LAST, PLAYER, FIRST, SECOND, LATER), 3, LAST)

        // When
        val after = ran(ran(fight, DndFrame.EndTurn).second, DndFrame.EndTurn).second
        val actual = Triple(after.combat?.order, after.combat?.round, after.combat?.current)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every goblin kept for a count comes in, however their counts and rounds fall together`() {
        // Given
        val plan = FightPlan(
            listOf(
                FightPlan.Arrival(Arrives.Count(2, 0), LATER, Monster.Id(GOBLIN_WARRIOR), Square(9, 1)),
                FightPlan.Arrival(Arrives.Count(3, 99), LAST, Monster.Id(GOBLIN_WARRIOR), Square(9, 2), setOf(PLAYER, FIRST, SECOND)),
                FightPlan.Arrival(Arrives.Count(3, 10), LATEST, Monster.Id(GOBLIN_WARRIOR), Square(9, 3), setOf(SECOND)),
                FightPlan.Arrival(Arrives.Count(2, 10), LATE, Monster.Id(GOBLIN_WARRIOR), Square(9, 4), setOf(SECOND)),
            ),
            emptyMap(),
            emptyList(),
        )
        val expected = emptyList<ActorId>() to listOf(LAST, PLAYER, FIRST, LATE, LATEST, SECOND, LATER)

        // When
        val after = (1..MAX_TURNS / 2).fold(theFight(plan, round = 1, whose = PLAYER)) { state, _ -> ran(state, DndFrame.EndTurn).second }
        val actual = after.combat?.plan?.arrivals?.map { it.actor } to after.combat?.order

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player the only one left, a goblin kept for a count ahead of it comes in ahead of it and takes the turn`() {
        // Given
        val fight = theFight(keptForTheCount(behind = setOf(PLAYER)), round = 1, whose = PLAYER, second = 0).let { state ->
            DndState(state.actors.values.map { if (it.id == FIRST) it.copy(hp = 0) else it }, state.gold, state.difficulty, state.combat)
        }
        val expected = Triple(listOf(LATER, PLAYER, FIRST, SECOND), 2, LATER)

        // When
        val actual = passed(fight).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two goblins come in ahead of the one whose turn it is leave the turn with that one`() {
        // Given
        val plan = FightPlan(
            listOf(
                FightPlan.Arrival(Arrives.Count(2, 10), LATER, Monster.Id(GOBLIN_WARRIOR), Square(9, 1), setOf(FIRST)),
                FightPlan.Arrival(Arrives.Count(2, 10), LAST, Monster.Id(GOBLIN_WARRIOR), Square(9, 2), setOf(FIRST)),
            ),
            emptyMap(),
            emptyList(),
        )
        val fight = theFight(plan, round = 2, whose = FIRST)
        val arrived = DndEvent.MonstersArrived(
            listOf(aFreshGoblin(LATER), aFreshGoblin(LAST)), mapOf(LATER to Square(9, 1), LAST to Square(9, 2)), FIRST,
        )
        val expected = listOf(PLAYER, LATER, LAST, FIRST, SECOND) to FIRST

        // When
        val after = fight.apply(arrived)
        val actual = after.combat?.order to after.combat?.current

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin kept for a count is refused coming in ahead of one not in the order`() {
        // Given
        val fight = theFight(keptForTheCount(), round = 2, whose = FIRST)
        val expected = "Only monsters a fight keeps for later arrive in it"

        // When
        val actual = assertFailsWith<Refusal> {
            fight.apply(DndEvent.MonstersArrived(listOf(aFreshGoblin(LATER)), mapOf(LATER to Square(9, 1)), ActorId("nobody")))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}

private const val MAX_TURNS = 40
