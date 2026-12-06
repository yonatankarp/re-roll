package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemSetting
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Every expected value here is what the TypeScript fixture (tests/fixtures/system-d6/index.ts) says or gives for the
// same seed (scratchpad oracle-d6.ts). The Kotlin dice are the same generator, so the numbers must match. The
// oracle hands every handler a player with one luck, as these tests do; the fixture reads the state only to answer
// d6:hasLuck, and never what the adventure has planned for an encounter's end. Only a check, a round with a foe and
// the start of a run roll: every other handler leaves the dice it is handed alone (scratchpad oracle-d6-rolls.ts).

private val X = requireNotNull(ContentId.parse("a:foe/x"))
private val Y = requireNotNull(ContentId.parse("a:foe/y"))
private val E = Encounter.Id("e")
private val PLAYER_WITH_ONE_LUCK = D6State(mapOf(ActorId("player") to 1))

private fun dice(seed: String) = SeededDice(RngState.fromSeed(seed))

private val NO_WAY_OUT = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = false)

private fun round(seed: String) = D6System.runFrame(D6Frame.Round(E, listOf(X, Y)), PLAYER_WITH_ONE_LUCK, dice(seed))

/** What a handler rolled with the dice it was handed, beside what came of it. */
private data class Rolled<T>(val gave: T, val rolls: List<Dice.Roll>)

private fun <T> rolled(seed: String, handler: (Dice) -> T): Rolled<T> {
    val dice = dice(seed)
    return Rolled(handler(dice), dice.rolls)
}

private val NO_ROLLS = emptyList<Dice.Roll>()

private fun payCost(remaining: List<ContentId>, cost: Cost) =
    rolled("z") { D6System.runFrame(D6Frame.PayCost(E, remaining, cost), PLAYER_WITH_ONE_LUCK, it) }

/** What a d6 handler wants next: each of [frames] run, in this order. */
private fun running(vararg frames: D6Frame): List<Next<D6Frame, ChooseCost>> = frames.map { Next.Run(it) }

private val NOTHING_NEXT = running()

/** The decision a round stopped on, opened without a type test: a round that ran on instead fails the test. */
private fun stoppedOn(next: List<Next<D6Frame, ChooseCost>>): Decision<D6Frame, ChooseCost> =
    when (val only = next.single()) {
        is Next.Ask -> only.decision
        is Next.Run -> error("The round did not stop to ask: ${only.frame}")
    }

private fun costDecision() = stoppedOn(round("round-0").next)

/** What a round came to when it stops to ask the player, as a test can compare it. */
private data class Asked(
    val events: List<Occurrence<LuckChanged>>,
    val id: String,
    val actor: ActorId,
    val prompt: String,
    val options: List<Pair<String, String>>,
    val resume: ChooseCost,
)

/** What a system says it is, as a test can compare it. */
private data class Defined(
    val id: String,
    val version: String,
    val outcomes: List<String>,
    val notMiss: List<String>?,
    val contentKinds: Map<String, String>,
)

class D6SystemTest {
    // d6System's id, version, outcomes and contentKinds (oracle-d6-definition.ts; the version is slice12's
    // oracle-d6-version.ts). Its frames, events, effects and predicates
    // are classes here and need no names: the adapter that saves them names them (slice 29).
    @Test
    fun `says what the typescript fixture says it is`() {
        // Given
        val expected = Defined(
            id = "d6",
            version = "1.0.0",
            outcomes = listOf("hit", "mixed", "miss"),
            notMiss = listOf("hit", "mixed"),
            contentKinds = mapOf("tricks" to "trick", "foes" to "foe"),
        )

        // When
        val definition = D6System.definition
        val actual = Defined(
            id = definition.id.value,
            version = definition.version.toString(),
            outcomes = definition.outcomes.keys.map { it.value },
            notMiss = definition.outcomes.named(Outcomes.Name("notMiss"))?.map { it.value },
            contentKinds = definition.contentKinds.mapValues { it.value.idPrefix },
        )

        // Then
        assertEquals(expected, actual)
    }

    // The fixture keys luck by each actor's id and reads neither a name, a role nor a setting: one roll below 3 for
    // each member, whatever was chosen ("createRun" rows of oracle-d6-rolls.ts).
    @Test
    fun `starts each party member with luck from the dice`() {
        // Given
        val ids = listOf("player", "companion-1", "companion-2", "companion-3").map(::ActorId)
        val party = ids.zip(listOf("You", "Ana", "Bo", "Cy")) { id, name ->
            val role = if (id == ActorId.PLAYER) RunSetup.Member.Role.Player else RunSetup.Member.Role.Companion
            RunSetup.Member(id, name, role)
        }
        val hard = SystemSetting.Id("difficulty") to Option.Id("hard")
        val rows = mapOf(
            ("oracle:world" to emptyMap<SystemSetting.Id, Option.Id>()) to listOf(1, 1, 2, 0),
            ("seed-2:world" to emptyMap<SystemSetting.Id, Option.Id>()) to listOf(2, 1, 1, 1),
            ("oracle:world" to mapOf(hard)) to listOf(1, 1, 2, 0),
            ("seed-2:world" to mapOf(hard, SystemSetting.Id("other") to Option.Id("x"))) to listOf(2, 1, 1, 1),
        )
        val expected = rows.mapValues { (_, luck) ->
            Rolled(D6State(ids.zip(luck).toMap()), luck.map { Dice.Roll(3, it) })
        }

        // When
        val actual = rows.keys.associateWith { (seed, settings) ->
            rolled(seed) { D6System.createRun(RunSetup(settings, party, it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `resolves a checks outcome from one die`() {
        // Given
        // Seeds check-0 to check-11 roll 3 3 6 6 3 6 3 4 2 2 5 3.
        val low =
            listOf("mixed", "mixed", "hit", "hit", "mixed", "hit", "mixed", "mixed", "miss", "miss", "hit", "mixed")
        val high =
            listOf("miss", "miss", "hit", "hit", "miss", "hit", "miss", "mixed", "miss", "miss", "mixed", "miss")
        val rows = listOf(Risk.Low to low, Risk.High to high).flatMap { (risk, outcomes) ->
            outcomes.mapIndexed { seed, outcome -> Triple(risk, seed, outcome) }
        }
        val opportunity: List<Occurrence<LuckChanged>> = listOf(Occurrence.Told(NarrativeEvent.GmOpportunity))
        val expected = rows.associate { (risk, seed, outcome) ->
            val events = if (outcome == "miss") opportunity else emptyList()
            "$risk risk, seed check-$seed" to Triple(outcome, events, NOTHING_NEXT)
        }

        // When
        val actual = rows.associate { (risk, seed, _) ->
            val result = D6System.resolveCheck(D6Check(risk), PLAYER_WITH_ONE_LUCK, dice("check-$seed"))
            "$risk risk, seed check-$seed" to Triple(result.outcome.value, result.events, result.next)
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `starts an encounter with a round against every foe`() {
        // Given
        val roadside = Encounter.Id("roadside")
        val expectedEvents: List<Occurrence<LuckChanged>> =
            listOf(Occurrence.Told(NarrativeEvent.EncounterStarted(roadside)))
        val expectedNext = running(D6Frame.Round(roadside, listOf(X, Y)))
        val expectedRolls = NO_ROLLS

        // When
        val result = rolled("s") {
            D6System.startEncounter(D6Encounter(roadside, listOf(X, Y)), NO_WAY_OUT, PLAYER_WITH_ONE_LUCK, it)
        }
        val actualEvents = result.gave.events
        val actualNext = result.gave.next
        val actualRolls = result.rolls

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedNext, actualNext)
        assertEquals(expectedRolls, actualRolls)
    }

    @Test
    fun `a round of five or six defeats the first foe`() {
        // Given
        val seeds = listOf(1, 2, 3, 5, 7, 11)
        val defeated: List<Occurrence<LuckChanged>> =
            listOf(Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("a:foe/x"))))
        val next = running(D6Frame.Round(E, listOf(Y)))
        val expected = seeds.associateWith { defeated to next }

        // When
        val actual = seeds.associateWith { seed -> round("round-$seed").let { it.events to it.next } }

        // Then
        assertEquals(expected, actual)
    }

    // Seeds 0 and 9 roll 3. Seed 23 rolls 4 (scratchpad oracle-d6-more.ts), the edge below a defeat. The round stops on
    // the decision and asks for nothing else; the decision resumes with the encounter and the foes still standing.
    @Test
    fun `a round of three or four asks the player for a cost`() {
        // Given
        val seeds = listOf(0, 9, 23)
        val asked = Asked(
            events = emptyList(),
            id = "d6:cost:e:a:foe/x",
            actor = ActorId("player"),
            prompt = "You win through, but at what cost?",
            options = listOf("spendLuck" to "Spend your luck", "takeTime" to "Take your time"),
            resume = ChooseCost(E, listOf(X, Y)),
        )
        val expected = seeds.associateWith { asked }

        // When
        val actual = seeds.associateWith { seed ->
            val result = round("round-$seed")
            val decision = stoppedOn(result.next)
            Asked(
                result.events, decision.id, decision.actor, decision.prompt,
                decision.options.map { it.id.value to it.label }, decision.resume,
            )
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a round of one or two stalls and is fought again`() {
        // Given
        val seeds = listOf(4, 6, 8, 10)
        val opportunity: List<Occurrence<LuckChanged>> = listOf(Occurrence.Told(NarrativeEvent.GmOpportunity))
        val again = running(D6Frame.Round(E, listOf(X, Y)))
        val expected = seeds.associateWith { opportunity to again }

        // When
        val actual = seeds.associateWith { seed -> round("round-$seed").let { it.events to it.next } }

        // Then
        assertEquals(expected, actual)
    }

    // TypeScript emits encounterEnded with no outcome, which meant won.
    @Test
    fun `a round with no foes ends the encounter`() {
        // Given
        val dice = dice("z")
        val expectedEvents: List<Occurrence<LuckChanged>> =
            listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(Encounter.Id("e"), Encounter.Outcome.Victory)))
        val expectedNext = NOTHING_NEXT
        val expectedRolls = emptyList<Dice.Roll>()

        // When
        val result = D6System.runFrame(D6Frame.Round(E, emptyList()), PLAYER_WITH_ONE_LUCK, dice)
        val actualEvents = result.events
        val actualNext = result.next
        val actualRolls = dice.rolls

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedNext, actualNext)
        assertEquals(expectedRolls, actualRolls, "an ended encounter must not use up a roll")
    }

    @Test
    fun `paying with luck defeats the foe`() {
        // Given
        val expectedEvents: List<Occurrence<LuckChanged>> =
            listOf(
                Occurrence.Own(LuckChanged(ActorId("player"), -1)),
                Occurrence.Told(NarrativeEvent.ActorDefeated(ActorId("a:foe/x"))),
            )
        val expectedNext = running(D6Frame.Round(E, listOf(Y)))
        val expectedRolls = NO_ROLLS

        // When
        val result = payCost(listOf(X, Y), Cost.SpendLuck)
        val actualEvents = result.gave.events
        val actualNext = result.gave.next
        val actualRolls = result.rolls

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedNext, actualNext)
        assertEquals(expectedRolls, actualRolls)
    }

    @Test
    fun `taking time fights the same round again`() {
        // Given
        val expectedEvents = emptyList<Occurrence<LuckChanged>>()
        val expectedWaitedNext = running(D6Frame.Round(E, listOf(X, Y)))
        val expectedNobodyLeftNext = running(D6Frame.Round(E, emptyList()))
        val expectedRolls = NO_ROLLS

        // When
        val waited = payCost(listOf(X, Y), Cost.TakeTime)
        val actualWaitedEvents = waited.gave.events
        val actualWaitedNext = waited.gave.next
        val actualWaitedRolls = waited.rolls
        val nobodyLeft = payCost(emptyList(), Cost.SpendLuck)
        val actualNobodyLeftEvents = nobodyLeft.gave.events
        val actualNobodyLeftNext = nobodyLeft.gave.next
        val actualNobodyLeftRolls = nobodyLeft.rolls

        // Then
        assertEquals(expectedEvents, actualWaitedEvents)
        assertEquals(expectedWaitedNext, actualWaitedNext)
        assertEquals(expectedRolls, actualWaitedRolls)
        assertEquals(expectedEvents, actualNobodyLeftEvents, "luck is not spent on a foe who is not there")
        assertEquals(expectedNobodyLeftNext, actualNobodyLeftNext)
        assertEquals(expectedRolls, actualNobodyLeftRolls)
    }

    // The TypeScript resume frame is d6:payCost with the answer added.
    @Test
    fun `the cost decision resumes into paying it`() {
        // Given
        val expectedSpend: D6Frame = D6Frame.PayCost(E, listOf(X, Y), Cost.SpendLuck)
        val expectedTake: D6Frame = D6Frame.PayCost(E, listOf(X, Y), Cost.TakeTime)

        // When
        val actualSpend = costDecision().answered(Option.Id("spendLuck"))
        val actualTake = costDecision().answered(Option.Id("takeTime"))

        // Then
        assertEquals(expectedSpend, actualSpend)
        assertEquals(expectedTake, actualTake)
    }

    // CostSchema in the fixture allows only these two answers.
    @Test
    fun `a cost is one of the two on offer`() {
        // Given
        val answers = listOf("nonsense", "SpendLuck", "spendluck")
        val expected = answers.associateWith { "Not a cost: $it" }

        // When
        val actual = answers.associateWith { answer ->
            assertFailsWith<IllegalArgumentException> {
                ChooseCost(E, listOf(X, Y)).answered(Option.Id(answer))
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    // "own" rows of scratchpad slice10/oracle-events.ts: the fixture's reducer over its own event. An actor nobody
    // has heard of starts from no luck, and one actor's luck leaves the others' alone. The system is handed only its
    // own event; the TypeScript fixture is handed the shared ones too and gives back the state it was given for each
    // (the "narrative" rows), which cannot be written here.
    @Test
    fun `a luck change changes that actors luck and no other actors`() {
        // Given
        val player = ActorId("player")
        val companion = ActorId("c")
        val rows = listOf(
            Triple(mapOf(player to 1), LuckChanged(player, -1), mapOf(player to 0)),
            Triple(emptyMap(), LuckChanged(companion, 2), mapOf(companion to 2)),
            Triple(mapOf(player to 1), LuckChanged(companion, 2), mapOf(player to 1, companion to 2)),
            Triple(mapOf(player to 1, companion to 2), LuckChanged(companion, -2), mapOf(player to 1, companion to 0)),
            Triple(mapOf(player to 0), LuckChanged(player, 3), mapOf(player to 3)),
        )
        val expected = rows.map { (_, _, luck) -> D6State(luck) }

        // When
        val actual = rows.map { (luck, event, _) -> D6System.applyEvent(D6State(luck), event) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `gaining luck is an event for the player`() {
        // Given
        val expectedEvents: List<Occurrence<LuckChanged>> = listOf(Occurrence.Own(LuckChanged(ActorId("player"), 2)))
        val expectedNext = NOTHING_NEXT
        val expectedRolls = NO_ROLLS

        // When
        val result = rolled("z") { D6System.applyEffect(GainLuck(2), PLAYER_WITH_ONE_LUCK, it) }
        val actualEvents = result.gave.events
        val actualNext = result.gave.next
        val actualRolls = result.rolls

        // Then
        assertEquals(expectedEvents, actualEvents)
        assertEquals(expectedNext, actualNext)
        assertEquals(expectedRolls, actualRolls)
    }

    @Test
    fun `has luck compares the players luck`() {
        // Given
        val rows = mapOf(
            "at least 1, with 1" to (HasLuck(1) to PLAYER_WITH_ONE_LUCK),
            "at least 2, with 1" to (HasLuck(2) to PLAYER_WITH_ONE_LUCK),
            "at least 1, with none on record" to (HasLuck(1) to D6State(emptyMap())),
            "a companion's luck is not the player's" to (HasLuck(1) to D6State(mapOf(ActorId("c") to 5))),
        )
        val expected = mapOf(
            "at least 1, with 1" to true,
            "at least 2, with 1" to false,
            "at least 1, with none on record" to false,
            "a companion's luck is not the player's" to false,
        )

        // When
        val actual = rows.mapValues { (_, row) -> D6System.holds(row.first, row.second) }

        // Then
        assertEquals(expected, actual)
    }

    // The fixture's decidePolicy: decision.options[0].id, with no roll.
    @Test
    fun `an actor without a player takes the first option`() {
        // Given
        val expected = Rolled("spendLuck", NO_ROLLS)

        // When
        val actual = rolled("z") { D6System.decidePolicy(costDecision(), PLAYER_WITH_ONE_LUCK, it).value }

        // Then
        assertEquals(expected, actual)
    }
}
