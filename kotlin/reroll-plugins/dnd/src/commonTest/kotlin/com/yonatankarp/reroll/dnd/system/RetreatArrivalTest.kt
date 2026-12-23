package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.dnd.state.Retreat
import com.yonatankarp.reroll.dnd.state.after
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import kotlin.test.Test
import kotlin.test.assertEquals

// A fight met again after the party ran from it keeps what its encounter says of who arrives and what wins it, as the
// party left it: one still to arrive arrives as it would have, one that had arrived and still stands arrives again as it
// was left, and a line's creatures gone count as fallen. The fighter meets the roadside goblins again, the first goblin
// standing on 4 Hit Points and the second gone.

private val PLAYER = ActorId.PLAYER
private val FIRST = ROADSIDE_GOBLIN_1
private val SECOND = ROADSIDE_GOBLIN_2
private val CHIEF = ActorId("roadside:chief-1")
private val ROADSIDE = Encounter.Id("roadside")

private fun squares(vararg xy: Pair<Int, Int>) = xy.map { (x, y) -> Square(x, y) }

/** The two roadside goblins, both falling winning the fight, with the chief arriving in round 2. */
private val ROADSIDE_WITH_THE_CHIEF_ARRIVING = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 2, endsFight = 2),
    DndEncounter.Fielded(GOBLIN_CHIEF, 1, arrives = Arrives.Round(2)),
)

/** Three roadside goblins, two falling winning the fight. */
private val THREE_ON_THE_ROAD = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 3, endsFight = 2),
)

private val THIRD = ActorId("roadside:goblin-warrior-3")

/** A monster left on [hp] Hit Points, nothing else about it changed. */
private fun leftOn(hp: Int) = Retreat.Foe(hp, 0, Actor.Spent.Nothing, emptyList(), Actor.Exhaustion.of(0))

/** The fighter meeting the roadside fight again after running from it, the first goblin on 4 and [also] as told. */
private fun metAgain(also: Map<ActorId, Retreat.Foe> = emptyMap(), toArrive: Set<ActorId> = emptySet()): DndState =
    aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(ROADSIDE, Retreat(mapOf(FIRST to leftOn(4)) + also, toArrive)))
        .fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")

/** [this] fight once its turn has come round to round 2, and what arrives as it begins. */
private fun DndState.arrivingInRound2(): List<DndEvent> {
    val inRound2 = after(DndEvent.TurnAdvanced, DndEvent.TurnAdvanced)
    return inRound2.arrivingAsTheRoundBegins(1, SRD_RULEBOOK)
}

class RetreatArrivalTest {
    @Test
    fun `the chief still to arrive when the party ran is kept to arrive in the fight met again`() {
        // Given
        val expected = listOf(PLAYER, FIRST) to listOf(CHIEF)

        // When
        val fight = metAgain(toArrive = setOf(CHIEF))
        val actual = fight.combat?.order to fight.combat?.plan?.arrivals?.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief still to arrive when the party ran arrives fresh`() {
        // Given
        val expected = listOf(15)

        // When
        val actual = metAgain(toArrive = setOf(CHIEF)).arrivingInRound2()
            .filterIsInstance<DndEvent.MonstersArrived>().flatMap { it.monsters }.map { it.hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief that had arrived and was hurt arrives again as the party left it`() {
        // Given
        val expected = listOf(5)

        // When
        val actual = metAgain(also = mapOf(CHIEF to leftOn(5))).arrivingInRound2()
            .filterIsInstance<DndEvent.MonstersArrived>().flatMap { it.monsters }.map { it.hp }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief slain after it arrived does not arrive again`() {
        // Given
        val expected = emptyList<FightPlan.Arrival>()

        // When
        val actual = metAgain().combat?.plan?.arrivals

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin gone counts as fallen, so the fight is won once the one left falls`() {
        // Given
        val expected = listOf(FightPlan.Ending(listOf(FIRST), 1))

        // When
        val actual = metAgain().combat?.plan?.endings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `both goblins standing must both fall to win the fight met again`() {
        // Given
        val expected = listOf(FightPlan.Ending(listOf(FIRST, SECOND), 2))

        // When
        val actual = metAgain(also = mapOf(SECOND to leftOn(10))).combat?.plan?.endings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief not yet arrived when the party ran in round 1 is kept to arrive when the fight is met again`() {
        // Given
        val fight = aRunAs(SRD_FIGHTER).fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")
        val expected = listOf(CHIEF)

        // When
        val actual = fight.after(fled(fight, SRD_RULEBOOK)).fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")
            .combat?.plan?.arrivals?.map { it.actor }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one of three goblins gone, one more falling wins the fight that needed two`() {
        // Given
        val expected = listOf(FightPlan.Ending(listOf(FIRST, THIRD), 1))

        // When
        val actual = aRunAs(SRD_FIGHTER)
            .after(DndEvent.Retreated(ROADSIDE, Retreat(mapOf(FIRST to leftOn(4), THIRD to leftOn(7)), emptySet())))
            .fighting(THREE_ON_THE_ROAD, "start-0").combat?.plan?.endings

        // Then
        assertEquals(expected, actual)
    }
}
