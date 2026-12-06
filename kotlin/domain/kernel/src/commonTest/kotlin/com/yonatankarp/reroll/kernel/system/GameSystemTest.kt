package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Picked
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.SystemEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Every expected value here is what scratchpad oracle-coin.ts prints: the coin system written over the TypeScript
// seam (RunSetup, SystemContext, EncounterOptions of engine/kernel/system.ts) and rolled with the TypeScript dice.
// The loop of engine/run/turn.ts hands every handler the run's state and the dice (`systemContext`), and an
// encounter's start the adventure's plans as well.

private val FAIR = listOf("heads", "tails")
private val FLIPPED = listOf("tails", "heads")
private val THREE_FACED = listOf("heads", "edge", "tails")
private val TWO_HEADED = listOf("heads", "heads")
private val TWO_TAILED = listOf("tails", "tails")

private val DUEL = Encounter.Id("duel")

private fun dice(seed: String) = SeededDice(RngState.fromSeed(seed))

private fun member(id: String, name: String, role: PartyMember.Role) = PartyMember(ActorId(id), name, role)

private val YOU = member("player", "You", PartyMember.Role.Player)
private val ANA = member("ana", "Ana", PartyMember.Role.Companion)
private val BO = member("bo", "Bo", PartyMember.Role.Companion)
private val CY = member("cy", "Cy", PartyMember.Role.Companion)

/** What a handler rolled with the dice it was handed, beside what came of it. */
private data class Rolled<T>(val gave: T, val rolls: List<Dice.Roll>)

private fun <T> rolled(seed: String, handler: (Dice) -> T): Rolled<T> {
    val dice = dice(seed)
    return Rolled(handler(dice), dice.rolls)
}

private fun below(count: Int, vararg values: Int) = values.map { Dice.Roll(count, it) }

class GameSystemTest {
    // Rule: a story maps each outcome key to what happens next, so a check must come out as one of the system's
    // keys. A group is a story's shorthand for several keys, not a result.
    @Test
    fun aCheckComesOutAsOneOfTheSystemsOutcomes() {
        // Given
        val keys = listOf("heads", "edge", "tails")
        val expected = keys.associateWith { it }
        val strays = listOf("rim", "either", "Tails")
        val expectedRefusals = strays.associateWith { "System coin: \"$it\" is not one of its outcomes" }

        // When
        val actual = keys.associateWith { CoinSystem.resolveCheck(Toss, Coin(listOf(it)), dice("coin")).outcome.value }
        val actualRefusals = strays.associateWith { stray ->
            assertFailsWith<IllegalStateException> {
                CoinSystem.resolveCheck(Toss, Coin(listOf(stray)), dice("coin"))
            }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    // "check" rows. Seeds coin-0, coin-2, coin-3 and coin-6 roll 1, 1, 1, 0 below 2 and 2, 1, 0, 1 below 3: the
    // same dice land a different face on a different coin, and the same coin a different face with other dice.
    @Test
    fun aCheckIsDecidedFromTheStateAndTheDiceItIsHanded() {
        // Given
        val coins = mapOf("fair" to FAIR, "flipped" to FLIPPED, "three-faced" to THREE_FACED, "edge" to listOf("edge"))
        val expected = mapOf(
            ("fair" to "coin-0") to Rolled("tails", below(2, 1)),
            ("fair" to "coin-2") to Rolled("tails", below(2, 1)),
            ("fair" to "coin-3") to Rolled("tails", below(2, 1)),
            ("fair" to "coin-6") to Rolled("heads", below(2, 0)),
            ("flipped" to "coin-0") to Rolled("heads", below(2, 1)),
            ("flipped" to "coin-2") to Rolled("heads", below(2, 1)),
            ("flipped" to "coin-3") to Rolled("heads", below(2, 1)),
            ("flipped" to "coin-6") to Rolled("tails", below(2, 0)),
            ("three-faced" to "coin-0") to Rolled("tails", below(3, 2)),
            ("three-faced" to "coin-2") to Rolled("edge", below(3, 1)),
            ("three-faced" to "coin-3") to Rolled("heads", below(3, 0)),
            ("three-faced" to "coin-6") to Rolled("edge", below(3, 1)),
            ("edge" to "coin-0") to Rolled("edge", below(1, 0)),
            ("edge" to "coin-2") to Rolled("edge", below(1, 0)),
            ("edge" to "coin-3") to Rolled("edge", below(1, 0)),
            ("edge" to "coin-6") to Rolled("edge", below(1, 0)),
        )

        // When
        val actual = expected.keys.associateWith { (coin, seed) ->
            rolled(seed) { CoinSystem.resolveCheck(Toss, Coin(coins.getValue(coin)), it).outcome.value }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "createRun" rows. A setting chosen picks the coin, one for some other setting does not; each companion costs
    // one roll, in the party's order, and a player none; the holder is whoever has the player's role, by name,
    // wherever in the party they stand.
    @Test
    fun aRunStartsFromTheSettingsThePartyAndTheDiceItIsHanded() {
        // Given
        val parties = mapOf(
            "alone" to listOf(YOU),
            "three" to listOf(YOU, ANA, BO),
            "named" to listOf(member("player", "Hero", PartyMember.Role.Player), ANA),
            "companion first" to listOf(ANA, YOU, BO),
            "two players" to listOf(YOU, member("twin", "Twin", PartyMember.Role.Player)),
            "all companions" to listOf(ANA, BO, CY),
        )
        val settings = mapOf(
            "none" to emptyMap(),
            "fair" to mapOf(CoinSystem.COIN to Option.Id("fair")),
            "two-headed" to mapOf(CoinSystem.COIN to CoinSystem.TWO_HEADED),
            "another's" to mapOf(SystemSetting.Id("other") to CoinSystem.TWO_HEADED),
        )
        val expected = mapOf(
            Triple("alone", "none", "run-1:world") to Rolled(Coin(FAIR, 0, listOf("You")), emptyList()),
            Triple("alone", "two-headed", "run-2:world") to Rolled(Coin(TWO_HEADED, 0, listOf("You")), emptyList()),
            Triple("three", "none", "run-1:world") to Rolled(Coin(FAIR, 12, listOf("You")), below(10, 5, 7)),
            Triple("three", "fair", "run-2:world") to Rolled(Coin(FAIR, 16, listOf("You")), below(10, 9, 7)),
            Triple("three", "two-headed", "run-1:world") to
                Rolled(Coin(TWO_HEADED, 12, listOf("You")), below(10, 5, 7)),
            Triple("three", "another's", "run-2:world") to Rolled(Coin(FAIR, 16, listOf("You")), below(10, 9, 7)),
            Triple("named", "none", "run-1:world") to Rolled(Coin(FAIR, 5, listOf("Hero")), below(10, 5)),
            Triple("named", "two-headed", "run-2:world") to Rolled(Coin(TWO_HEADED, 9, listOf("Hero")), below(10, 9)),
            Triple("companion first", "fair", "run-1:world") to Rolled(Coin(FAIR, 12, listOf("You")), below(10, 5, 7)),
            Triple("two players", "none", "run-1:world") to Rolled(Coin(FAIR, 0, listOf("You", "Twin")), emptyList()),
            Triple("all companions", "none", "run-1:world") to Rolled(Coin(FAIR, 13, emptyList()), below(10, 5, 7, 1)),
            Triple("all companions", "two-headed", "run-2:world") to
                Rolled(Coin(TWO_HEADED, 25, emptyList()), below(10, 9, 7, 9)),
        )

        // When
        val actual = expected.keys.associateWith { (party, chosen, seed) ->
            rolled(seed) { CoinSystem.createRun(RunSetup(settings.getValue(chosen), parties.getValue(party), it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "start" rows, over the six ways the kernel lets the three plans be filled in. Seed coin-0 rolls 1 below 2
    // and coin-6 rolls 0, so the fair coin lands tails and then heads; the two-headed coin wins on the dice that
    // lose with the two-tailed one.
    @Test
    fun anEncounterStartsFromThePlansTheStateAndTheDiceItIsHanded() {
        // Given
        val started = NarrativeEvent.EncounterStarted(DUEL)
        val won = listOf(started, NarrativeEvent.EncounterEnded(DUEL, Encounter.Outcome.Victory))
        val fled = listOf(started, NarrativeEvent.EncounterEnded(DUEL, Encounter.Outcome.Flee))
        val lost = listOf(started, NarrativeEvent.EncounterEnded(DUEL, Encounter.Outcome.Defeat))
        val fell = listOf(
            started,
            NarrativeEvent.ActorDefeated(ActorId("player")),
            NarrativeEvent.EncounterEnded(DUEL, Encounter.Outcome.Defeat),
        )
        val noWayOut = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = false)
        val noWayOutCarryOn = Encounter.Options(canFlee = false, standOffWins = false, defeatContinues = true)
        val wayOut = Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = false)
        val wayOutCarryOn = Encounter.Options(canFlee = true, standOffWins = false, defeatContinues = true)
        val standOff = Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = false)
        val standOffCarryOn = Encounter.Options(canFlee = true, standOffWins = true, defeatContinues = true)
        val expected: Map<Triple<List<String>, String, Encounter.Options>, Rolled<List<SystemEvent>>> = mapOf(
            Triple(TWO_HEADED, "coin-0", noWayOut) to Rolled(won, below(2, 1)),
            Triple(TWO_HEADED, "coin-0", noWayOutCarryOn) to Rolled(won, below(2, 1)),
            Triple(TWO_HEADED, "coin-0", wayOut) to Rolled(won, below(2, 1)),
            Triple(TWO_HEADED, "coin-0", wayOutCarryOn) to Rolled(won, below(2, 1)),
            Triple(TWO_HEADED, "coin-0", standOff) to Rolled(won, below(2, 1)),
            Triple(TWO_HEADED, "coin-0", standOffCarryOn) to Rolled(won, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", noWayOut) to Rolled(fell, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", noWayOutCarryOn) to Rolled(lost, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", wayOut) to Rolled(fled, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", wayOutCarryOn) to Rolled(fled, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", standOff) to Rolled(won, below(2, 1)),
            Triple(TWO_TAILED, "coin-0", standOffCarryOn) to Rolled(won, below(2, 1)),
            Triple(FAIR, "coin-0", noWayOut) to Rolled(fell, below(2, 1)),
            Triple(FAIR, "coin-0", noWayOutCarryOn) to Rolled(lost, below(2, 1)),
            Triple(FAIR, "coin-0", wayOut) to Rolled(fled, below(2, 1)),
            Triple(FAIR, "coin-0", wayOutCarryOn) to Rolled(fled, below(2, 1)),
            Triple(FAIR, "coin-0", standOff) to Rolled(won, below(2, 1)),
            Triple(FAIR, "coin-0", standOffCarryOn) to Rolled(won, below(2, 1)),
            Triple(FAIR, "coin-6", noWayOut) to Rolled(won, below(2, 0)),
            Triple(FAIR, "coin-6", noWayOutCarryOn) to Rolled(won, below(2, 0)),
            Triple(FAIR, "coin-6", wayOut) to Rolled(won, below(2, 0)),
            Triple(FAIR, "coin-6", wayOutCarryOn) to Rolled(won, below(2, 0)),
            Triple(FAIR, "coin-6", standOff) to Rolled(won, below(2, 0)),
            Triple(FAIR, "coin-6", standOffCarryOn) to Rolled(won, below(2, 0)),
        )

        // When
        val actual = expected.keys.associateWith { (faces, seed, options) ->
            rolled(seed) { CoinSystem.startEncounter(Duel(DUEL), options, Coin(faces), it).events }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The "flip" half of the "check" rows: a frame of the system's own is run on the state and the dice of the
    // moment it is run, not of the moment it was made.
    @Test
    fun aFrameIsRunOnTheStateAndTheDiceItIsHanded() {
        // Given
        val expected: Map<Pair<List<String>, String>, Rolled<List<SystemEvent>>> = mapOf(
            (FAIR to "coin-0") to Rolled(listOf(Landed("tails")), below(2, 1)),
            (FAIR to "coin-6") to Rolled(listOf(Landed("heads")), below(2, 0)),
            (FLIPPED to "coin-0") to Rolled(listOf(Landed("heads")), below(2, 1)),
            (FLIPPED to "coin-6") to Rolled(listOf(Landed("tails")), below(2, 0)),
            (THREE_FACED to "coin-0") to Rolled(listOf(Landed("tails")), below(3, 2)),
            (THREE_FACED to "coin-2") to Rolled(listOf(Landed("edge")), below(3, 1)),
            (THREE_FACED to "coin-3") to Rolled(listOf(Landed("heads")), below(3, 0)),
        )

        // When
        val actual = expected.keys.associateWith { (faces, seed) ->
            rolled(seed) { CoinSystem.runFrame(Flip, Coin(faces), it).events }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "windfall" rows: seeds windfall-0 to windfall-2 roll 2, 4 and 3 on a d6, added to the purse of the state.
    @Test
    fun anEffectIsAppliedToTheStateWithTheDiceItIsHanded() {
        // Given
        val expected: Map<Pair<Int, String>, Rolled<List<SystemEvent>>> = mapOf(
            (0 to "windfall-0") to Rolled(listOf(Won(2)), below(6, 1)),
            (0 to "windfall-1") to Rolled(listOf(Won(4)), below(6, 3)),
            (0 to "windfall-2") to Rolled(listOf(Won(3)), below(6, 2)),
            (5 to "windfall-0") to Rolled(listOf(Won(7)), below(6, 1)),
            (5 to "windfall-1") to Rolled(listOf(Won(9)), below(6, 3)),
            (40 to "windfall-0") to Rolled(listOf(Won(42)), below(6, 1)),
            (40 to "windfall-2") to Rolled(listOf(Won(43)), below(6, 2)),
        )

        // When
        val actual = expected.keys.associateWith { (purse, seed) ->
            rolled(seed) { CoinSystem.applyEffect(Windfall, Coin(FAIR, purse), it).events }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "policy" rows. decidePolicy in engine/run/turn.ts is handed the dice as every handler is, and a roll it
    // makes is logged like any other. Seeds policy-0, policy-1 and policy-5 roll 0, 1 and 2 below 3.
    @Test
    fun aPolicyAnswersFromTheStateAndTheDiceItIsHanded() {
        // Given
        val options = listOf("a", "b", "c").map { Option(Option.Id(it), it.uppercase()) }
        val asked = Decision("whose-call", ActorId("ana"), "Whose call?", options, Resume(::Picked))
        val alone = Decision("no-choice", ActorId("ana"), "Whose call?", options.take(1), Resume(::Picked))
        val expected = mapOf(
            Triple(asked, 0, "policy-0") to Rolled("a", below(3, 0)),
            Triple(asked, 0, "policy-1") to Rolled("b", below(3, 1)),
            Triple(asked, 0, "policy-5") to Rolled("c", below(3, 2)),
            Triple(asked, 1, "policy-0") to Rolled("b", below(3, 0)),
            Triple(asked, 1, "policy-1") to Rolled("c", below(3, 1)),
            Triple(asked, 1, "policy-5") to Rolled("a", below(3, 2)),
            Triple(asked, 2, "policy-0") to Rolled("c", below(3, 0)),
            Triple(asked, 2, "policy-1") to Rolled("a", below(3, 1)),
            Triple(asked, 2, "policy-5") to Rolled("b", below(3, 2)),
            Triple(asked, 7, "policy-0") to Rolled("b", below(3, 0)),
            Triple(asked, 7, "policy-5") to Rolled("a", below(3, 2)),
            Triple(alone, 3, "policy-0") to Rolled("a", below(1, 0)),
        )

        // When
        val actual = expected.keys.associateWith { (decision, purse, seed) ->
            rolled(seed) { CoinSystem.decidePolicy(decision, Coin(FAIR, purse), it).value }
        }

        // Then
        assertEquals(expected, actual)
    }

    // TypeScript nextDecision returns null when the system waits on nothing; a system with no turns need not say so.
    @Test
    fun aSystemWaitsOnNoDecisionUnlessItSaysSo() {
        // Given
        val expected: Decision? = null

        // When
        val actual = CoinSystem.nextDecision(Coin(FAIR))

        // Then
        assertEquals(expected, actual)
    }
}
