package com.yonatankarp.reroll.testing.d6

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.system.ActorId
import com.yonatankarp.reroll.kernel.system.AwaitDecision
import com.yonatankarp.reroll.kernel.system.Encounter
import com.yonatankarp.reroll.kernel.system.Frame
import com.yonatankarp.reroll.kernel.system.NarrativeEvent
import com.yonatankarp.reroll.kernel.system.Option
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Every expected value here is what the TypeScript fixture (tests/fixtures/system-d6/index.ts) says or gives for the
// same seed (scratchpad oracle-d6.ts). The Kotlin dice are the same generator, so the numbers must match.

private val X = requireNotNull(ContentId.parse("a:foe/x"))
private val Y = requireNotNull(ContentId.parse("a:foe/y"))
private val E = Encounter.Id("e")
private val PLAYER_WITH_ONE_LUCK = D6State(mapOf(ActorId("player") to 1))

private fun dice(seed: String) = SeededDice(RngState.fromSeed(seed))

private fun round(seed: String) = D6System.runFrame(D6Frame.Round(E, listOf(X, Y)), dice(seed))

private fun costDecision() = assertIs<AwaitDecision>(round("round-0").frames.single()).decision

class D6SystemTest {
    @Test
    fun startsEachPartyMemberWithLuckFromTheDice() {
        val party = listOf("player", "companion-1", "companion-2", "companion-3").map(::ActorId)
        val expected = mapOf("oracle:world" to listOf(1, 1, 2, 0), "seed-2:world" to listOf(2, 1, 1, 1))
        for ((seed, luck) in expected) {
            val state = D6System.createRun(RunSetup(party, dice(seed)))
            assertEquals(D6State(party.zip(luck).toMap()), state, seed)
        }
    }

    @Test
    fun resolvesAChecksOutcomeFromOneDie() {
        // Seeds check-0 to check-11 roll 3 3 6 6 3 6 3 4 2 2 5 3.
        val low = listOf("mixed", "mixed", "hit", "hit", "mixed", "hit", "mixed", "mixed", "miss", "miss", "hit", "mixed")
        val high = listOf("miss", "miss", "hit", "hit", "miss", "hit", "miss", "mixed", "miss", "miss", "mixed", "miss")
        for ((risk, outcomes) in listOf(Risk.Low to low, Risk.High to high)) {
            outcomes.forEachIndexed { seed, outcome ->
                val result = D6System.resolveCheck(D6Check(risk), dice("check-$seed"))
                assertEquals(outcome, result.outcome.value, "$risk risk, seed check-$seed")
                val opportunity = if (outcome == "miss") listOf(NarrativeEvent.GmOpportunity) else emptyList()
                assertEquals<List<SystemEvent>>(opportunity, result.events, "$risk risk, seed check-$seed")
                assertEquals(emptyList(), result.frames)
            }
        }
    }

    @Test
    fun startsAnEncounterWithARoundAgainstEveryFoe() {
        val started = D6System.startEncounter(D6Encounter(Encounter.Id("roadside"), listOf(X, Y)))
        assertEquals<List<SystemEvent>>(listOf(NarrativeEvent.EncounterStarted(Encounter.Id("roadside"))), started.events)
        assertEquals<List<Frame>>(listOf(D6Frame.Round(Encounter.Id("roadside"), listOf(X, Y))), started.frames)
    }

    @Test
    fun aRoundOfFiveOrSixDefeatsTheFirstFoe() {
        for (seed in listOf(1, 2, 3, 5, 7, 11)) {
            val result = round("round-$seed")
            assertEquals<List<SystemEvent>>(listOf(NarrativeEvent.ActorDefeated(ActorId("a:foe/x"))), result.events, "seed $seed")
            assertEquals<List<Frame>>(listOf(D6Frame.Round(E, listOf(Y))), result.frames, "seed $seed")
        }
    }

    // Seeds 0 and 9 roll 3. Seed 23 rolls 4 (scratchpad oracle-d6-more.ts), the edge below a defeat.
    @Test
    fun aRoundOfThreeOrFourAsksThePlayerForACost() {
        for (seed in listOf(0, 9, 23)) {
            val result = round("round-$seed")
            assertEquals(emptyList(), result.events, "seed $seed")
            val decision = assertIs<AwaitDecision>(result.frames.single(), "seed $seed").decision
            assertEquals("d6:cost:e:a:foe/x", decision.id)
            assertEquals(ActorId("player"), decision.actor)
            assertEquals("You win through, but at what cost?", decision.prompt)
            assertEquals(
                listOf("spendLuck" to "Spend your luck", "takeTime" to "Take your time"),
                decision.options.map { it.id.value to it.label },
            )
        }
    }

    @Test
    fun aRoundOfOneOrTwoStallsAndIsFoughtAgain() {
        for (seed in listOf(4, 6, 8, 10)) {
            val result = round("round-$seed")
            assertEquals<List<SystemEvent>>(listOf(NarrativeEvent.GmOpportunity), result.events, "seed $seed")
            assertEquals<List<Frame>>(listOf(D6Frame.Round(E, listOf(X, Y))), result.frames, "seed $seed")
        }
    }

    // TypeScript emits encounterEnded with no outcome, which meant won.
    @Test
    fun aRoundWithNoFoesEndsTheEncounter() {
        val dice = dice("z")
        val result = D6System.runFrame(D6Frame.Round(E, emptyList()), dice)
        assertEquals<List<SystemEvent>>(listOf(NarrativeEvent.EncounterEnded(Encounter.Id("e"))), result.events)
        assertEquals(emptyList(), result.frames)
        assertEquals(emptyList(), dice.rolls, "an ended encounter must not use up a roll")
    }

    @Test
    fun payingWithLuckDefeatsTheFoe() {
        val result = D6System.runFrame(D6Frame.PayCost(E, listOf(X, Y), Cost.SpendLuck), dice("z"))
        assertEquals(listOf(LuckChanged(ActorId("player"), -1), NarrativeEvent.ActorDefeated(ActorId("a:foe/x"))), result.events)
        assertEquals<List<Frame>>(listOf(D6Frame.Round(E, listOf(Y))), result.frames)
    }

    @Test
    fun takingTimeFightsTheSameRoundAgain() {
        val waited = D6System.runFrame(D6Frame.PayCost(E, listOf(X, Y), Cost.TakeTime), dice("z"))
        assertEquals(emptyList(), waited.events)
        assertEquals<List<Frame>>(listOf(D6Frame.Round(E, listOf(X, Y))), waited.frames)

        val nobodyLeft = D6System.runFrame(D6Frame.PayCost(E, emptyList(), Cost.SpendLuck), dice("z"))
        assertEquals(emptyList(), nobodyLeft.events, "luck is not spent on a foe who is not there")
        assertEquals<List<Frame>>(listOf(D6Frame.Round(E, emptyList())), nobodyLeft.frames)
    }

    // The TypeScript resume frame is d6:payCost with the answer added.
    @Test
    fun theCostDecisionResumesIntoPayingIt() {
        assertEquals<Frame>(D6Frame.PayCost(E, listOf(X, Y), Cost.SpendLuck), costDecision().answered(Option.Id("spendLuck")))
        assertEquals<Frame>(D6Frame.PayCost(E, listOf(X, Y), Cost.TakeTime), costDecision().answered(Option.Id("takeTime")))
    }

    // CostSchema in the fixture allows only these two answers.
    @Test
    fun aCostIsOneOfTheTwoOnOffer() {
        for (answer in listOf("nonsense", "SpendLuck", "spendluck")) {
            assertFailsWith<IllegalArgumentException>("\"$answer\"") { ChooseCost(E, listOf(X, Y)).answered(Option.Id(answer)) }
        }
    }

    @Test
    fun onlyLuckChangesChangeState() {
        assertEquals(
            D6State(mapOf(ActorId("player") to 0)),
            D6System.applyEvent(PLAYER_WITH_ONE_LUCK, LuckChanged(ActorId("player"), -1)),
        )
        assertEquals(
            D6State(mapOf(ActorId("c") to 2)),
            D6System.applyEvent(D6State(emptyMap()), LuckChanged(ActorId("c"), 2)),
            "an actor nobody has heard of starts from no luck",
        )
        assertEquals(
            D6State(mapOf(ActorId("player") to 1, ActorId("c") to 2)),
            D6System.applyEvent(PLAYER_WITH_ONE_LUCK, LuckChanged(ActorId("c"), 2)),
            "one actor's luck leaves the others' alone",
        )
        assertSame(PLAYER_WITH_ONE_LUCK, D6System.applyEvent(PLAYER_WITH_ONE_LUCK, NarrativeEvent.GmOpportunity))
    }

    @Test
    fun gainingLuckIsAnEventForThePlayer() {
        val result = D6System.applyEffect(GainLuck(2))
        assertEquals<List<SystemEvent>>(listOf(LuckChanged(ActorId("player"), 2)), result.events)
        assertEquals(emptyList(), result.frames)
    }

    @Test
    fun hasLuckComparesThePlayersLuck() {
        assertTrue(D6System.holds(HasLuck(1), PLAYER_WITH_ONE_LUCK))
        assertFalse(D6System.holds(HasLuck(2), PLAYER_WITH_ONE_LUCK))
        assertFalse(D6System.holds(HasLuck(1), D6State(emptyMap())))
        assertFalse(D6System.holds(HasLuck(1), D6State(mapOf(ActorId("c") to 5))), "a companion's luck is not the player's")
    }

    // The fixture's decidePolicy: decision.options[0].id.
    @Test
    fun anActorWithoutAPlayerTakesTheFirstOption() {
        assertEquals("spendLuck", D6System.decidePolicy(costDecision()).value)
    }
}
