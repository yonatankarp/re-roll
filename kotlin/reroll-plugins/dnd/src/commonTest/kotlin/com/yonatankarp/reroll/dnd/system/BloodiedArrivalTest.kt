package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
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

// The goblin chief, kept until a goblin warrior is Bloodied (10 Hit Points, so at 5 or fewer), comes into the fight the
// moment the fight is looked at with a goblin warrior so, last in the order. The player, the fighter, stands on 5,5
// and has the turn; the goblin warrior stands on 5,1.

private val PLAYER = ActorId.PLAYER
private val FIRST_GOBLIN = ActorId("goblin-1")
private val CHIEF = ActorId("chief-1")

private fun keptUntilAGoblinIsBloodied(breaks: Map<ActorId, FightPlan.Breaks> = emptyMap()) = FightPlan(
    listOf(FightPlan.Arrival(Arrives.Bloodied(GOBLIN_WARRIOR), CHIEF, Monster.Id(GOBLIN_CHIEF), Square(9, 1))), breaks, emptyList(),
)

private fun theFight(vararg foes: Actor, player: Actor = thePlayer(SRD_FIGHTER), plan: FightPlan = keptUntilAGoblinIsBloodied()) =
    anArena(player to Square(5, 5), *foes.mapIndexed { place, it -> it to Square(5 + place, 1) }.toTypedArray(), plan = plan)

/** What the rules' own steps did as the fight was looked at in [state], every frame it gives after it. */
private fun lookedAt(state: DndState): Pair<List<Occurrence<DndEvent>>, DndState> {
    var now = state
    val happened = mutableListOf<Occurrence<DndEvent>>()
    val frames = ArrayDeque(listOf<DndFrame>(DndFrame.CheckCombatEnd))
    while (frames.isNotEmpty()) {
        val result = ARENA_RULES.runFrame(frames.removeFirst(), now, noDice())
        happened += result.events
        now = now.after(result.events)
        result.next.reversed().forEach { if (it is Next.Run) frames.addFirst(it.frame) }
    }
    return happened to now
}

private fun List<Occurrence<DndEvent>>.own() = mapNotNull { (it as? Occurrence.Own)?.event }

class BloodiedArrivalTest {
    @Test
    fun `the chief kept until a goblin is bloodied arrives once the goblin is at half its hit points, last in the order`() {
        // Given
        val fight = theFight(aGoblin(FIRST_GOBLIN, hp = 5))
        val expected = Triple(
            listOf(DndEvent.MonstersArrived(listOf(aFreshChief(CHIEF)), mapOf(CHIEF to Square(9, 1)))),
            listOf(PLAYER, FIRST_GOBLIN, CHIEF),
            0,
        )

        // When
        val (happened, after) = lookedAt(fight)
        val actual = Triple(happened.own().filterIsInstance<DndEvent.MonstersArrived>(), after.combat?.order, after.combat?.index)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief kept until a goblin is bloodied has not arrived with the goblin one hit point above half`() {
        // Given
        val fight = theFight(aGoblin(FIRST_GOBLIN, hp = 6))
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(CHIEF)

        // When
        val (happened, after) = lookedAt(fight)
        val actual = happened to after.combat?.plan?.arrivals?.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief kept until a goblin is bloodied arrives when the goblin drops from full to none`() {
        // Given
        val fight = theFight(aGoblin(FIRST_GOBLIN, hp = 0))
        val expected = listOf(CHIEF)

        // When
        val actual = lookedAt(fight).first.own().filterIsInstance<DndEvent.MonstersArrived>().flatMap { it.monsters.map(Actor::id) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin surrendering as it is bloodied does not win the fight before the chief it brings arrives`() {
        // Given
        val fight = theFight(aGoblin(FIRST_GOBLIN, hp = 5), plan = keptUntilAGoblinIsBloodied(mapOf(FIRST_GOBLIN to FightPlan.Breaks(null, Break.Bloodied()))))
        val expected = Triple(false, Square(9, 1), true)

        // When
        val (happened, after) = lookedAt(fight)
        val actual = Triple(DndEvent.CombatEnded in happened.own(), after.combat?.placement?.positions?.get(CHIEF), after.combat != null)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the party all down as a goblin is bloodied loses once the chief has arrived`() {
        // Given
        val fight = theFight(aGoblin(FIRST_GOBLIN, hp = 5), player = thePlayer(SRD_FIGHTER, hp = 0))
        val expected = listOf(true, true)

        // When
        val happened = lookedAt(fight).first
        val actual = listOf(happened.own().any { it is DndEvent.MonstersArrived }, Occurrence.Told(NarrativeEvent.PartyDefeated) in happened)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fight is won with every foe down though the chief waits on a goblin warrior that never was in it`() {
        // Given
        val fight = theFight(aGoblin(ActorId("boss-1"), hp = 0, statBlock = GOBLIN_CHIEF))
        val expected = true

        // When
        val actual = DndEvent.CombatEnded in lookedAt(fight).first.own()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief kept until a goblin is bloodied does not arrive as a round begins`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(FIRST_GOBLIN) to Square(5, 1), index = 1, plan = keptUntilAGoblinIsBloodied())
        val expected = listOf(CHIEF)

        // When
        val after = fight.after(ARENA_RULES.runFrame(DndFrame.FinishTurn, fight, noDice()).events)
        val actual = after.combat?.plan?.arrivals?.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }
}
