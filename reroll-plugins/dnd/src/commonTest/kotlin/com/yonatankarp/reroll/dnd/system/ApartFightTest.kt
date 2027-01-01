package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.PendingCondition
import com.yonatankarp.reroll.dnd.state.damaged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A fight for those the story set apart, on the road and on the seed that has the one who rolls first win its
// Initiative on a 14 over the goblins' 9 and 3 and stand on the party's first start, 2,4. Those set apart fight it
// alone; the rest of the party is not in it, neither acting nor attacked, and keeps what the story left it for its own
// next fight. With no living member apart, there is no one to fight it, and it is lost before anyone joins it.

private val PLAYER = ActorId.PLAYER

/** The fighter pregen and its ally, a fighter too. */
private fun theFighterAndItsAlly() = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY))

/** Who is in the fight's order and where each one stands. */
private fun DndState.orderAndPlaces() = Pair(combat?.order, combat?.placement?.positions)

private val THE_GOBLINS_PLACES = arrayOf(ROADSIDE_GOBLIN_1 to Square(9, 4), ROADSIDE_GOBLIN_2 to Square(9, 6))

/** What the story is told as this fight is looked at to see whether it is over. */
private fun DndState.toldAtItsEnd(): List<NarrativeEvent> =
    THE_RULES.runFrame(DndFrame.CheckCombatEnd, this, noDice()).events.filterIsInstance<Occurrence.Told>().map { it.event }

/**
 * What the story is told as [encounter], the road's fight for those apart unless told otherwise, begins from this run
 * under the [rules] and the story's [options], and of what it runs first.
 */
private fun DndState.toldOnceBegun(
    encounter: DndEncounter = ROADSIDE_APART,
    rules: DndSystem = THE_RULES,
    options: Encounter.Options = LOST_GOES_ON,
): List<NarrativeEvent> {
    val begun = rules.startEncounter(encounter, options, this, seeded("start-0"))
    val started = after(begun.events)
    val ran = begun.next.filterIsInstance<Next.Run<DndFrame>>().flatMap { rules.runFrame(it.frame, started, noDice()).events }
    return (begun.events + ran).filterIsInstance<Occurrence.Told>().map { it.event }
}

/** A made-up goblin that sunlight burns, so none is fielded, in the glade under the sky in daylight, for those apart. */
private val A_SUNLIT_GLADE_APART =
    when (val result = DndEncounter.of(Encounter.Id("glade"), listOf(DndEncounter.Fielded(testMonster("sun-burnt"), 1)), null, null, sunlight = true, apart = true)) {
        is DndEncounter.Result.Built -> result.encounter
        is DndEncounter.Result.Refused -> error("Refused: ${result.findings}")
    }

private val THE_ORDER_REFUSED = "A fight's order is not everyone in it once"

/**
 * This run as [encounter], the road's fight for those apart unless told otherwise, would begin from it, but with the
 * fight's order changed by [reordered]:
 * the log a fight never writes.
 */
private fun DndState.startingWithTheOrder(encounter: DndEncounter = ROADSIDE_APART, reordered: (List<ActorId>) -> List<ActorId>): DndState {
    val begun = THE_RULES.startEncounter(encounter, NO_WAY_OUT, this, seeded("start-0")).events
        .filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.filterIsInstance<DndEvent.CombatStarted>().single()
    return apply(
        DndEvent.CombatStarted(
            begun.encounter, begun.monsters, reordered(begun.order), begun.placement, begun.terrain, begun.options, begun.loot, begun.partyShare,
        ),
    )
}

/** This run once those apart have beaten the road's fight for them, both goblins downed by a blow. */
private fun DndState.roadsideWonApart(): DndState {
    val fight = fighting(ROADSIDE_APART, "start-0").afterAll(damaged(ROADSIDE_GOBLIN_1, 100), damaged(ROADSIDE_GOBLIN_2, 100))
    return fight.after(THE_RULES.runFrame(DndFrame.CheckCombatEnd, fight, noDice()).events)
}

private val ROADSIDE = Encounter.Id("roadside")

private val LOST_ON_THE_ROAD = listOf<NarrativeEvent>(NarrativeEvent.EncounterEnded(ROADSIDE, Encounter.Outcome.Defeat))

private val LOST_UNFOUGHT_ON_THE_ROAD = listOf(NarrativeEvent.EncounterStarted(ROADSIDE)) + LOST_ON_THE_ROAD

class ApartFightTest {
    @Test
    fun `an ally set apart fights the fight for those apart alone, on the party's first start`() {
        // Given
        val expected = Pair(listOf(ALLY, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), mapOf(ALLY to Square(2, 4), *THE_GOBLINS_PLACES))

        // When
        val actual = theFighterAndItsAlly().withApart(ALLY).fighting(ROADSIDE_APART, "start-0").orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character set apart fights it alone, its ally left out`() {
        // Given
        val expected = Pair(listOf(PLAYER, ROADSIDE_GOBLIN_1, ROADSIDE_GOBLIN_2), mapOf(PLAYER to Square(2, 4), *THE_GOBLINS_PLACES))

        // When
        val actual = theFighterAndItsAlly().withApart(PLAYER).fighting(ROADSIDE_APART, "start-0").orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally left out of the fight takes no turn in it`() {
        // Given
        val fight = theFighterAndItsAlly().withApart(PLAYER).fighting(ROADSIDE_APART, "start-0")
        val expected = false

        // When
        val actual = played(fight, 40, seeded("turns")).first.any { it.actor == ALLY }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ally left out of the fight is never attacked in it`() {
        // Given
        val fight = theFighterAndItsAlly().withApart(PLAYER).fighting(ROADSIDE_APART, "start-0")
        val expected = fight.actors.getValue(ALLY)

        // When
        val actual = played(fight, 40, seeded("turns")).second.actors.getValue(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's character dying alone apart defeats the party, whatever the story would carry on from`() {
        // Given
        val fight = theFighterAndItsAlly().withApart(PLAYER).fighting(ROADSIDE_APART, "start-0", options = LOST_GOES_ON)
        val expected = listOf<NarrativeEvent>(NarrativeEvent.PartyDefeated)

        // When
        val actual = fight.afterAll(DndEvent.ExhaustedToDeath(PLAYER)).toldAtItsEnd()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally dying alone apart loses the fight, and the story carries on from its defeat`() {
        // Given
        val fight = theFighterAndItsAlly().withApart(ALLY).fighting(ROADSIDE_APART, "start-0", options = LOST_GOES_ON)
        val expected = LOST_ON_THE_ROAD

        // When
        val actual = fight.afterAll(DndEvent.ExhaustedToDeath(ALLY)).toldAtItsEnd()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one set apart the fight for those apart is lost before anyone joins it`() {
        // Given
        val expected = LOST_UNFOUGHT_ON_THE_ROAD

        // When
        val actual = theFighterAndItsAlly().toldOnceBegun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one set apart and no defeat planned the fight for those apart lost unfought defeats the party`() {
        // Given
        val expected = listOf(NarrativeEvent.EncounterStarted(ROADSIDE), NarrativeEvent.PartyDefeated)

        // When
        val actual = theFighterAndItsAlly().toldOnceBegun(options = NO_WAY_OUT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one set apart a fight for those apart with no foe fielded is still lost, not won`() {
        // Given
        val glade = Encounter.Id("glade")
        val expected = listOf(NarrativeEvent.EncounterStarted(glade), NarrativeEvent.EncounterEnded(glade, Encounter.Outcome.Defeat))

        // When
        val actual = aRunAs(SRD_FIGHTER, LIGHT_RULES).toldOnceBegun(A_SUNLIT_GLADE_APART, LIGHT_RULES)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the one set apart already dead the fight for those apart is lost before anyone joins it`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY, hp = 0, failures = 3)).withApart(ALLY)
        val expected = LOST_UNFOUGHT_ON_THE_ROAD

        // When
        val actual = run.toldOnceBegun()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every living member apart the fight for those apart is fought as the party's own`() {
        // Given
        val run = theFighterAndItsAlly().withApart(PLAYER).withApart(ALLY)
        val expected = run.fighting(ROADSIDE_FIGHT, "start-0").orderAndPlaces()

        // When
        val actual = run.fighting(ROADSIDE_APART, "start-0").orderAndPlaces()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a condition the story left on the ally not apart waits for its own next fight`() {
        // Given
        val onTheAlly = PendingCondition(ALLY, Condition.Poisoned)
        val run = theFighterAndItsAlly().afterAll(
            DndEvent.ConditionPending(PendingCondition(PLAYER, Condition.Poisoned)),
            DndEvent.ConditionPending(onTheAlly),
        ).withApart(PLAYER)
        val expected = listOf(onTheAlly)

        // When
        val actual = run.fighting(ROADSIDE_APART, "start-0").pending

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log leaving out of a fight both a member set apart and one not is refused`() {
        // Given
        val run = theFighterAndItsAlly().withApart(ALLY)
        val expected = THE_ORDER_REFUSED

        // When
        val actual = assertFailsWith<Refusal> { run.startingWithTheOrder { it - ALLY } }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log leaving out of a fight for the player's character apart one ally not apart while the other fights is refused`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY), aCompanion(ALLY_2)).withApart(PLAYER)
        val expected = THE_ORDER_REFUSED

        // When
        val actual = assertFailsWith<Refusal> { run.startingWithTheOrder { listOf(PLAYER, ALLY) + it.drop(1) } }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log leaving out of a fight both a member set apart and one not, while another apart fights, is refused`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY), aCompanion(ALLY_2)).withApart(PLAYER).withApart(ALLY)
        val expected = THE_ORDER_REFUSED

        // When
        val actual = assertFailsWith<Refusal> { run.startingWithTheOrder { it - ALLY } }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally left out of the fight for those apart, dying with a failed death save, is left so by its end`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY, hp = 0, failures = 1)).withApart(PLAYER)
        val expected = run.actors.getValue(ALLY)

        // When
        val actual = run.roadsideWonApart().actors.getValue(ALLY)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally left out of the fight for those apart keeps an effect that ends with a fight`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).joinedBy(aCompanion(ALLY, effects = listOf(conditioned(Condition.Poisoned)))).withApart(PLAYER)
        val expected = run.actors.getValue(ALLY).effects

        // When
        val actual = run.roadsideWonApart().actors.getValue(ALLY).effects

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a log of a fight with no one of the party in it is refused`() {
        // Given
        val expected = THE_ORDER_REFUSED

        // When
        val actual = assertFailsWith<Refusal> {
            theFighterAndItsAlly().startingWithTheOrder(ROADSIDE_FIGHT) { order -> order.filter { it != PLAYER && it != ALLY } }
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
