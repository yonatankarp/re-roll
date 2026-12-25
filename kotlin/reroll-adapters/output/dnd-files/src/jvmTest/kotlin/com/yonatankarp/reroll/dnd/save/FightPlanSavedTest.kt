package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.system.GOBLIN_CHIEF
import com.yonatankarp.reroll.dnd.system.GOBLIN_WARRIOR
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// What an encounter said of how its fight goes on is kept in the fight and in the event that began it, and read back
// as it was, one arriving at an Initiative count with those it comes in ahead of; a plan naming anyone the fight
// cannot hold is refused.

private const val THE_STATE = "save.log.0.events.0.state.system"

private val THE_CHIEF = ActorId("rearguard:chief-1")
private val THE_SECOND_GOBLIN = ActorId("rearguard:goblin-warrior-2")
private val THE_THIRD_GOBLIN = ActorId("rearguard:goblin-warrior-3")

/** The third goblin kept for count 10 of round 3, ahead of the rogue, who rolled below it. */
private val AT_THE_COUNT = FightPlan.Arrival(Arrives.Count(3, 10), THE_THIRD_GOBLIN, Monster.Id(GOBLIN_WARRIOR), Square(11, 7), setOf(THE_ROGUE))

/**
 * The chief arriving in round 2 on a square kept for it, a second goblin with no room left for it once a goblin warrior
 * is Bloodied, and a third at an Initiative count.
 */
private val ARRIVALS = listOf(
    FightPlan.Arrival(Arrives.Round(2), THE_CHIEF, Monster.Id(GOBLIN_CHIEF), Square(10, 7)),
    FightPlan.Arrival(Arrives.Bloodied(GOBLIN_WARRIOR), THE_SECOND_GOBLIN, Monster.Id(GOBLIN_WARRIOR), null),
    AT_THE_COUNT,
)

/**
 * A plan of every kind: monsters still to arrive, every kind of break, for one monster and for its whole line, and a
 * fight won once the goblin falls.
 */
private val EVERY_KIND_OF_PLAN = FightPlan(
    ARRIVALS,
    mapOf(
        THE_GOBLIN to FightPlan.Breaks(Break.Bloodied(), Break.AtHp(3, group = true)),
        THE_CHIEF to FightPlan.Breaks(Break.Bloodied(group = true), Break.Falls(listOf(GOBLIN_WARRIOR), count = 2, group = true)),
        THE_SECOND_GOBLIN to FightPlan.Breaks(Break.Falls(listOf(GOBLIN_WARRIOR)), null),
    ),
    listOf(FightPlan.Ending(listOf(THE_GOBLIN), 1)),
)

/** The rearguard fight under [plan], everything else as a save of every kind of state holds it. */
private fun theFightUnder(plan: FightPlan) = DndState(
    listOf(THE_DYING_CLERIC, THE_THIEF, THE_GOBLIN_WARRIOR),
    combat = Combat(
        THE_REARGUARD, THE_FIGHT.order, THE_FIGHT.index, THE_FIGHT.round, THE_FIGHT.placement, THE_FIGHT.terrain,
        THE_FIGHT.options, THE_FIGHT.loot, THE_FIGHT.calmRounds, THE_FIGHT.moved, THE_FIGHT.partyShare,
        THE_FIGHT.dropped, THE_FIGHT.picture, plan,
    ),
)

class FightPlanSavedTest {
    @Test
    fun `a fight under a plan of every kind reads back as it was`() {
        // Given
        val save = aSaveHolding(state = theFightUnder(EVERY_KIND_OF_PLAN))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight begun under a plan of every kind reads back as it was`() {
        // Given
        val started = DndEvent.CombatStarted(
            THE_REARGUARD, listOf(THE_GOBLIN_WARRIOR), listOf(THE_GOBLIN, ActorId.PLAYER, THE_ROGUE), THE_PLACEMENT,
            THE_GROUND, SOMEWHERE_TO_FLEE, THE_LOOT, PartyShare.of(1.5), THE_PICTURE, EVERY_KIND_OF_PLAN,
        )
        val save = aSaveHolding(events = listOf(started))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plan that has a monster arrive which is already in the fight is malformed at the state`() {
        // Given
        val plan = FightPlan(listOf(FightPlan.Arrival(Arrives.Round(2), THE_GOBLIN, Monster.Id(GOBLIN_WARRIOR), null)), emptyMap(), emptyList())
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = theFightUnder(plan))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plan that has a member of the party give up is malformed at the state`() {
        // Given
        val plan = FightPlan(emptyList(), mapOf(THE_ROGUE to FightPlan.Breaks(Break.Bloodied(), null)), emptyList())
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = theFightUnder(plan))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plan that has someone not in the fight give up is malformed at the state`() {
        // Given
        val plan = FightPlan(emptyList(), mapOf(THE_CHIEF to FightPlan.Breaks(null, Break.AtHp(5))), emptyList())
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = theFightUnder(plan))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plan whose fight is won once a member of the party or someone not in the fight falls is malformed at the state`() {
        // Given
        val plans = listOf(THE_ROGUE, THE_CHIEF).map { FightPlan(emptyList(), emptyMap(), listOf(FightPlan.Ending(listOf(it), 1))) }
        val expected = List(2) { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE)) }

        // When
        val actual = plans.map { dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = theFightUnder(it)))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival whose trigger is of no kind known, or once bloodied without its monster, is malformed`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = theFightUnder(EVERY_KIND_OF_PLAN))).text
        val bloodied = """{"is":"bloodied","monster":"srd52:monster/goblin-warrior"}"""
        val damaged = listOf("""{"is":"sighted","monster":"srd52:monster/goblin-warrior"}""", """{"is":"bloodied"}""")
            .map { SavedText(written.replace(bloodied, it)) }
        val expected = List(2) { SaveFormat.Read.Unreadable::class } to true

        // When
        val actual = damaged.map { dndJsonSaves.read(it)::class } to (bloodied in written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival in a round with no round, or in round 1, is malformed`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = theFightUnder(EVERY_KIND_OF_PLAN))).text
        val inRoundTwo = """{"is":"round","round":2}"""
        val damaged = listOf("""{"is":"round"}""", """{"is":"round","round":1}""").map { SavedText(written.replace(inRoundTwo, it)) }
        val expected = List(2) { SaveFormat.Read.Unreadable::class } to true

        // When
        val actual = damaged.map { dndJsonSaves.read(it)::class } to (inRoundTwo in written)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight saved mid-round before an initiative count comes up reads back with its monster still kept for it`() {
        // Given
        val save = aSaveHolding(state = theFightUnder(FightPlan(listOf(AT_THE_COUNT), emptyMap(), emptyList())))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `monsters come in ahead of someone in the order read back as they were`() {
        // Given
        val arrived = DndEvent.MonstersArrived(listOf(THE_GOBLIN_WARRIOR), mapOf(THE_GOBLIN to Square(4, 1)), THE_ROGUE)
        val save = aSaveHolding(events = listOf(arrived))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(save))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `arrivals in a round, once bloodied and last in the order write nothing of a count`() {
        // Given
        val arrived = DndEvent.MonstersArrived(listOf(THE_GOBLIN_WARRIOR), mapOf(THE_GOBLIN to Square(4, 1)))
        val save = aSaveHolding(state = theFightUnder(FightPlan(ARRIVALS - AT_THE_COUNT, emptyMap(), emptyList())), events = listOf(arrived))
        val expected = listOf(false, false, false)

        // When
        val written = dndJsonSaves.write(save).text
        val actual = listOf("\"behind\"", "\"aheadOf\"", "\"count\"").map { it in written }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival at a count with no count, or in round 1, is malformed`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = theFightUnder(EVERY_KIND_OF_PLAN))).text
        val atTheCount = """{"is":"count","round":3,"count":10}"""
        val damaged = listOf("""{"is":"count","round":3}""", """{"is":"count","round":1,"count":10}""")
            .map { SavedText(written.replace(atTheCount, it)) }
        val expected = List(2) { SaveFormat.Read.Unreadable::class } to true

        // When
        val actual = damaged.map { dndJsonSaves.read(it)::class } to (atTheCount in written)

        // Then
        assertEquals(expected, actual)
    }
}
