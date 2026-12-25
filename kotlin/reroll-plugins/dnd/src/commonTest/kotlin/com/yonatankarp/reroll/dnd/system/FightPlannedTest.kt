package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.difficulty.PartyShare
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A fight keeps what its encounter said of how it goes on: who arrives later, and on which square kept for them, who
// gives up and when, and how many falling wins it. One still to arrive rolls no Initiative and stands nowhere yet.

private val PLAYER = ActorId.PLAYER
private val ROADSIDE_CHIEF = ActorId("roadside:chief-1")

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Square(x, y) }

/** The two roadside goblins with the chief arriving in round 2, on the road map's third monster start. */
private val ROADSIDE_WITH_THE_CHIEF_ARRIVING = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 2),
    DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Round(2)),
)

class FightPlannedTest {
    @Test
    fun `a monster still to arrive rolls nothing and stands nowhere, its start square kept for it`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)
        val goblins = listOf(aFreshGoblin(ROADSIDE_GOBLIN_1), aFreshGoblin(ROADSIDE_GOBLIN_2))
        val plan = FightPlan(
            listOf(FightPlan.Arrival(Arrives.Round(2), ROADSIDE_CHIEF, Monster.Id(GOBLIN_CHIEF), Square(10, 5))), emptyMap(), emptyList(),
        )
        val expected = Begun(
            aStart(
                ROADSIDE_WITH_THE_CHIEF_ARRIVING, goblins, listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2),
                placed(16, 11, PLAYER to Square(2, 4), ROADSIDE_GOBLIN_1 to Square(9, 4), ROADSIDE_GOBLIN_2 to Square(9, 6)),
                PartyShare.of(0.705),
                saw = THE_ROAD_SEEN_FROM_ITS_WEST,
                plan = plan,
            ),
            listOf(d20(14), d20(9), d20(3)),
        )

        // When
        val actual = begunOn(fighter, ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster kept until a goblin is bloodied is out of the order, kept in the plan with its trigger`() {
        // Given
        val encounter = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2),
            DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Bloodied(GOBLIN_WARRIOR)),
        )
        val expected = listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2).toSet() to listOf(
            FightPlan.Arrival(Arrives.Bloodied(GOBLIN_WARRIOR), ROADSIDE_CHIEF, Monster.Id(GOBLIN_CHIEF), Square(6, 1)),
        )

        // When
        val combat = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat
        val actual = combat?.order?.toSet() to combat?.plan?.arrivals

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster kept for an initiative count comes in ahead of those who rolled below it`() {
        // Given
        val encounter = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Count(2, 6)),
        )
        val expected = setOf(ROADSIDE_GOBLIN_2)

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan?.arrivals?.single()?.behind

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster kept for an initiative count comes in after one who rolled the count itself`() {
        // Given
        val encounter = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Count(2, 5)),
        )
        val expected = emptySet<ActorId>()

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan?.arrivals?.single()?.behind

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no map a monster still to arrive is set out in the rows with the rest`() {
        // Given
        val encounter = encounterOf(
            "roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2), DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Round(3)),
        )
        val expected = FightPlan(
            listOf(FightPlan.Arrival(Arrives.Round(3), ROADSIDE_CHIEF, Monster.Id(GOBLIN_CHIEF), Square(6, 1))), emptyMap(), emptyList(),
        )

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each monster of a line keeps the line's breaks, and the line falling wins the fight`() {
        // Given
        val encounter = encounterOf(
            "roadside", null,
            DndEncounter.Fielded(GOBLIN_CHIEF, 1, surrenders = Break.AtHp(5), endsFight = 1),
            DndEncounter.Fielded(GOBLIN_WARRIOR, 2, flees = Break.Falls(listOf(GOBLIN_CHIEF)), surrenders = Break.Bloodied(group = true)),
        )
        val fleeing = FightPlan.Breaks(Break.Falls(listOf(GOBLIN_CHIEF)), Break.Bloodied(group = true))
        val expected = FightPlan(
            emptyList(),
            mapOf(
                ROADSIDE_CHIEF to FightPlan.Breaks(null, Break.AtHp(5)),
                ROADSIDE_GOBLIN_1 to fleeing,
                ROADSIDE_GOBLIN_2 to fleeing,
            ),
            listOf(FightPlan.Ending(listOf(ROADSIDE_CHIEF), 1)),
        )

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won once two of a line fall counts every monster of the line`() {
        // Given
        val encounter = encounterOf("roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2, endsFight = 2))
        val expected = listOf(FightPlan.Ending(listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), 2))

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan?.endings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight won once one of a line of two falls asks for one`() {
        // Given
        val encounter = encounterOf("roadside", null, DndEncounter.Fielded(GOBLIN_WARRIOR, 2, endsFight = 1))
        val expected = listOf(FightPlan.Ending(listOf(ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), 1))

        // When
        val actual = aRunAs(SRD_FIGHTER).fighting(encounter, "start-0").combat?.plan?.endings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight whose plan has a member of the party give up is refused`() {
        // Given
        val plan = FightPlan(emptyList(), mapOf(PLAYER to FightPlan.Breaks(Break.Bloodied(), null)), emptyList())
        val started = startedUnder(plan)
        val expected = "A fight's plan or lair names someone not among its monsters"

        // When
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).apply(started) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight whose plan has a monster arrive that is already in it is refused`() {
        // Given
        val plan = FightPlan(
            listOf(FightPlan.Arrival(Arrives.Round(2), ROADSIDE_GOBLIN_1, Monster.Id(GOBLIN_WARRIOR), null)), emptyMap(), emptyList(),
        )
        val started = startedUnder(plan)
        val expected = "A fight's plan or lair names someone not among its monsters"

        // When
        val actual = assertFailsWith<Refusal> { aRunAs(SRD_FIGHTER).apply(started) }.message

        // Then
        assertEquals(expected, actual)
    }
}

// The roadside fight's start, as the fighter begins it on the first seed, under [plan].
private fun startedUnder(plan: FightPlan) = aStart(
    ROADSIDE_FIGHT, listOf(aFreshGoblin(ROADSIDE_GOBLIN_1), aFreshGoblin(ROADSIDE_GOBLIN_2)),
    listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2),
    placed(16, 11, PLAYER to Square(2, 4), ROADSIDE_GOBLIN_1 to Square(9, 4), ROADSIDE_GOBLIN_2 to Square(9, 6)),
    plan = plan,
).filterIsInstance<Occurrence.Own<DndEvent>>().single().event
