package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.encounter.Arrives
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.ROAD
import com.yonatankarp.reroll.dnd.grid.ROAD_PICTURE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemapOf
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.LeftFight.Way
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

/** Three roadside goblins, each surrendering once two of them are down. */
private val THREE_GIVING_UP_AFTER_TWO = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 3, surrenders = Break.Falls(listOf(GOBLIN_WARRIOR), 2)),
)

/** The two roadside goblins, each surrendering once the chief beside them is down. */
private val TWO_GIVING_UP_WITH_THE_CHIEF = encounterOf(
    "roadside",
    battlemapOf(ROAD, squares(2 to 4, 2 to 5, 2 to 6, 3 to 5), squares(9 to 4, 9 to 6, 10 to 5), ROAD_PICTURE),
    DndEncounter.Fielded(GOBLIN_WARRIOR, 2, surrenders = Break.Falls(listOf(GOBLIN_CHIEF))),
    DndEncounter.Fielded(GOBLIN_CHIEF, 1),
)

/** [actor] slain outright. */
private fun slain(actor: ActorId, hp: Int) = DndEvent.Damaged(actor, hp, critical = false, massive = false)

/** [this] fight once the party ran from it, then met again as [encounter]. */
private fun DndState.ranFromAndMetAgain(encounter: DndEncounter) = after(fled(this, SRD_RULEBOOK)).fighting(encounter, "start-0")

/** The arrivals of [this] fight once the turn has come round to round 2, each by its id with its Hit Points. */
private fun DndState.arrivedInRound2() =
    arrivingInRound2().filterIsInstance<DndEvent.MonstersArrived>().flatMap { it.monsters }.map { it.id to it.hp }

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

    @Test
    fun `the hurt chief run from twice, the second time before it came in again, stays hurt`() {
        // Given
        val ranFromOnce = aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(ROADSIDE, Retreat(mapOf(CHIEF to leftOn(5), FIRST to leftOn(10)), emptySet())))
        val expected = listOf(CHIEF to 5)

        // When
        val actual = ranFromOnce.fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")
            .ranFromAndMetAgain(ROADSIDE_WITH_THE_CHIEF_ARRIVING).arrivedInRound2()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an arrival is met as its own fight left it, not as another fight did`() {
        // Given
        val elsewhere = Retreat(mapOf(CHIEF to leftOn(5)), emptySet())
        val fight = aRunAs(SRD_FIGHTER).after(
            DndEvent.Retreated(ROADSIDE, Retreat(mapOf(FIRST to leftOn(4)), setOf(CHIEF))),
            DndEvent.Retreated(Encounter.Id("elsewhere"), elsewhere),
        ).fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0")
        val expected = listOf(CHIEF to 15)

        // When
        val actual = fight.arrivedInRound2()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin slain before the party ran counts to the break, so the last surrenders once one more falls`() {
        // Given
        val metAgain = aRunAs(SRD_FIGHTER).fighting(THREE_GIVING_UP_AFTER_TWO, "start-0").after(slain(FIRST, 10))
            .ranFromAndMetAgain(THREE_GIVING_UP_AFTER_TWO)
        val expected = listOf(null, Way.Surrendered)

        // When
        val before = metAgain.givingUp(metAgain.actors.getValue(THIRD), SRD_RULEBOOK)
        val after = metAgain.after(slain(SECOND, 10)).let { it.givingUp(it.actors.getValue(THIRD), SRD_RULEBOOK) }
        val actual = listOf(before, after)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the chief slain before the party ran leaves the goblins surrendering as the fight is met again`() {
        // Given
        val metAgain = aRunAs(SRD_FIGHTER).fighting(TWO_GIVING_UP_WITH_THE_CHIEF, "start-0").after(slain(CHIEF, 15))
            .ranFromAndMetAgain(TWO_GIVING_UP_WITH_THE_CHIEF)
        val expected = listOf(Way.Surrendered, Way.Surrendered)

        // When
        val actual = listOf(FIRST, SECOND).map { metAgain.givingUp(metAgain.actors.getValue(it), SRD_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after a long rest the hurt chief arrives fresh, and so does the one still to arrive`() {
        // Given
        val restedAfter = { kept: Retreat ->
            aRunAs(SRD_FIGHTER).after(DndEvent.Retreated(ROADSIDE, kept), DndEvent.RestFinished(Rest.Long, 8))
                .fighting(ROADSIDE_WITH_THE_CHIEF_ARRIVING, "start-0").arrivedInRound2()
        }
        val expected = listOf(listOf(CHIEF to 15), listOf(CHIEF to 15))

        // When
        val actual = listOf(
            restedAfter(Retreat(mapOf(FIRST to leftOn(4), CHIEF to leftOn(5)), emptySet())),
            restedAfter(Retreat(mapOf(FIRST to leftOn(4)), setOf(CHIEF))),
        )

        // Then
        assertEquals(expected, actual)
    }
}
