package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.TextAnswer
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Every expected value here is what the coin system gives for the seed named. A system's handlers of frames, effects
// and predicates have no test here: the kernel has no code that hands those handlers anything, so slices 18 and 20
// pin them.

private val FAIR = listOf("heads", "tails")
private val FLIPPED = listOf("tails", "heads")
private val THREE_FACED = listOf("heads", "edge", "tails")
private val TWO_HEADED = listOf("heads", "heads")

private fun dice(seed: String) = SeededDice(RngState.fromSeed(seed))

private fun member(id: String, name: String, role: RunSetup.Member.Role) = RunSetup.Member(ActorId(id), name, role)

private val YOU = member("player", "You", RunSetup.Member.Role.Player)
private val ANA = member("ana", "Ana", RunSetup.Member.Role.Companion)
private val BO = member("bo", "Bo", RunSetup.Member.Role.Companion)
private val CY = member("cy", "Cy", RunSetup.Member.Role.Companion)

/** What a handler rolled with the dice it was handed, beside what came of it. */
private data class Rolled<T>(val gave: T, val rolls: List<Dice.Roll>)

private fun <T> rolled(seed: String, handler: (Dice) -> T): Rolled<T> {
    val dice = dice(seed)
    return Rolled(handler(dice), dice.rolls)
}

private fun below(count: Int, vararg values: Int) = values.map { Dice.Roll(count, it) }

/**
 * A decision a check stops on, as a test can compare it: what it holds, and the frame each of its options answers
 * into, which is the system's own frame as it comes.
 */
private data class Asked(
    val id: String,
    val actor: ActorId,
    val prompt: String,
    val options: List<Pair<String, String>>,
    val resume: Again,
    val answered: List<Spin>,
)

private fun askedOf(id: String, vararg turns: String, text: TextAnswer? = null) =
    Decision(id, ActorId("ana"), "Spin it again?", turns.map { Option(Option.Id(it), it) }, Again, text = text)

private fun askedAgain(face: String) = Asked(
    "coin:again:$face",
    ActorId.PLAYER,
    "Spin it again?",
    listOf("1" to "Once", "2" to "Twice"),
    Again,
    listOf(Spin(1), Spin(2)),
)

class GameSystemTest {
    // Rule: a story maps each outcome key to what happens next, so a check must come out as one of the system's
    // keys. A group is a story's shorthand for several keys, not a result.
    @Test
    fun `a check comes out as one of the systems outcomes`() {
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

    // Rule: a policy answers a decision for an actor the player doesn't control, so its answer must be one of that
    // decision's options. The coin answers with its count of faces, so the same coin is refused by one decision and
    // accepted by another, and each refusal names the answer and the decision. A policy picks an option and types
    // nothing, so text the decision would take from the player is refused too.
    @Test
    fun `a policy answers with one of the options of the decision it is asked`() {
        // Given
        val onceOrTwice = askedOf("coin:again", "1", "2")
        val twiceOrThrice = askedOf("coin:more", "2", "3")
        val typed = askedOf("coin:typed", "1", "2", text = TextAnswer("Turns", 2))
        val coins = mapOf("one-faced" to listOf("edge"), "fair" to FAIR, "three-faced" to THREE_FACED)
        val asked = listOf(
            "one-faced" to onceOrTwice,
            "fair" to onceOrTwice,
            "fair" to twiceOrThrice,
            "three-faced" to twiceOrThrice,
        )
        val expected = mapOf(
            ("one-faced" to "coin:again") to "1",
            ("fair" to "coin:again") to "2",
            ("fair" to "coin:more") to "2",
            ("three-faced" to "coin:more") to "3",
        )
        val strays = listOf("three-faced" to onceOrTwice, "one-faced" to twiceOrThrice, "three-faced" to typed)
        val expectedRefusals = mapOf(
            ("three-faced" to "coin:again") to "Policy chose unknown option \"3\" for coin:again",
            ("one-faced" to "coin:more") to "Policy chose unknown option \"1\" for coin:more",
            ("three-faced" to "coin:typed") to "Policy chose unknown option \"3\" for coin:typed",
        )

        // When
        val actual = asked.associate { (coin, decision) ->
            (coin to decision.id) to CoinSystem.policy(decision, Coin(coins.getValue(coin)), dice("coin")).value
        }
        val actualRefusals = strays.associate { (coin, decision) ->
            (coin to decision.id) to assertFailsWith<IllegalStateException> {
                CoinSystem.policy(decision, Coin(coins.getValue(coin)), dice("coin"))
            }.message
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    // "check" rows. Seeds coin-0, coin-2, coin-3 and coin-6 roll 1, 1, 1, 0 below 2 and 2, 1, 0, 1 below 3: the
    // same dice land a different face on a different coin, and the same coin a different face with other dice.
    @Test
    fun `a check is decided from the state and the dice it is handed`() {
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

    // A check lists what happened in the order it happened, an
    // event of the system's own before one every system shares, and the kernel hands the list on as it came.
    @Test
    fun `a check hands on what happened in the order it happened`() {
        // Given
        val coins = mapOf("fair" to FAIR, "flipped" to FLIPPED, "three-faced" to THREE_FACED, "edge" to listOf("edge"))
        val landed = mapOf(
            ("fair" to "coin-0") to "tails",
            ("fair" to "coin-2") to "tails",
            ("fair" to "coin-3") to "tails",
            ("fair" to "coin-6") to "heads",
            ("flipped" to "coin-0") to "heads",
            ("flipped" to "coin-2") to "heads",
            ("flipped" to "coin-3") to "heads",
            ("flipped" to "coin-6") to "tails",
            ("three-faced" to "coin-0") to "tails",
            ("three-faced" to "coin-2") to "edge",
            ("three-faced" to "coin-3") to "heads",
            ("three-faced" to "coin-6") to "edge",
            ("edge" to "coin-0") to "edge",
            ("edge" to "coin-2") to "edge",
            ("edge" to "coin-3") to "edge",
            ("edge" to "coin-6") to "edge",
        )
        val expected = landed.mapValues { (_, face) ->
            listOf(Occurrence.Own(Landed(face)), Occurrence.Told(NarrativeEvent.GmOpportunity))
        }

        // When
        val actual = landed.keys.associateWith { (coin, seed) ->
            CoinSystem.resolveCheck(Toss, Coin(coins.getValue(coin)), dice(seed)).events
        }

        // Then
        assertEquals(expected, actual)
    }

    // A check lists what it wants next, the first to happen
    // first: a frame to run, a decision to wait on, another frame. The kernel hands the list on as it came, and the
    // decision still knows its resume as the system's own class, so each answer gives the system's own frame.
    @Test
    fun `a check hands on what it wants next in the order it asked for it`() {
        // Given
        val coins = mapOf("fair" to FAIR, "flipped" to FLIPPED, "three-faced" to THREE_FACED, "edge" to listOf("edge"))
        val landed = mapOf(
            ("fair" to "coin-0") to "tails",
            ("fair" to "coin-6") to "heads",
            ("flipped" to "coin-0") to "heads",
            ("flipped" to "coin-6") to "tails",
            ("three-faced" to "coin-0") to "tails",
            ("three-faced" to "coin-6") to "edge",
            ("edge" to "coin-0") to "edge",
            ("edge" to "coin-6") to "edge",
        )
        val expected = landed.mapValues { (_, face) -> listOf(Spin(1), askedAgain(face), Spin(2)) }

        // When
        val actual = landed.keys.associateWith { (coin, seed) ->
            CoinSystem.resolveCheck(Toss, Coin(coins.getValue(coin)), dice(seed)).next.map { next ->
                when (next) {
                    is Next.Run -> next.frame
                    is Next.Ask -> next.decision.let { asked ->
                        Asked(
                            asked.id,
                            asked.actor,
                            asked.prompt,
                            asked.options.map { it.id.value to it.label },
                            asked.resume,
                            asked.options.map { asked.answered(it.id) },
                        )
                    }
                }
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The start of a run, row by row. A setting chosen picks
    // the coin, one for some other setting does not; each companion costs one roll, in the party's order, and a
    // player none; the holder is whoever has the player's role, by name, wherever in the party they stand.
    @Test
    fun `a run starts from the settings the party and the dice it is handed`() {
        // Given
        val parties = mapOf(
            "alone" to listOf(YOU),
            "three" to listOf(YOU, ANA, BO),
            "named" to listOf(member("player", "Hero", RunSetup.Member.Role.Player), ANA),
            "companion first" to listOf(ANA, YOU, BO),
            "two players" to listOf(YOU, member("twin", "Twin", RunSetup.Member.Role.Player)),
            "all companions" to listOf(ANA, BO, CY),
        )
        val settings = mapOf(
            "none" to emptyMap(),
            "fair" to mapOf(CoinSystem.COIN to Option.Id("fair")),
            "two-headed" to mapOf(CoinSystem.COIN to CoinSystem.TWO_HEADED),
            "another's" to mapOf(SystemSetting.Id("other") to CoinSystem.TWO_HEADED),
        )
        val expected = mapOf(
            Triple("alone", "none", "run-1:world") to Rolled(Coin(FAIR, listOf("You")), emptyList()),
            Triple("alone", "two-headed", "run-2:world") to Rolled(Coin(TWO_HEADED, listOf("You")), emptyList()),
            Triple("three", "none", "run-1:world") to Rolled(Coin(FAIR, listOf("You")), below(10, 5, 7)),
            Triple("three", "fair", "run-2:world") to Rolled(Coin(FAIR, listOf("You")), below(10, 9, 7)),
            Triple("three", "two-headed", "run-1:world") to
                Rolled(Coin(TWO_HEADED, listOf("You")), below(10, 5, 7)),
            Triple("three", "another's", "run-2:world") to Rolled(Coin(FAIR, listOf("You")), below(10, 9, 7)),
            Triple("named", "none", "run-1:world") to Rolled(Coin(FAIR, listOf("Hero")), below(10, 5)),
            Triple("named", "two-headed", "run-2:world") to Rolled(Coin(TWO_HEADED, listOf("Hero")), below(10, 9)),
            Triple("companion first", "fair", "run-1:world") to Rolled(Coin(FAIR, listOf("You")), below(10, 5, 7)),
            Triple("two players", "none", "run-1:world") to Rolled(Coin(FAIR, listOf("You", "Twin")), emptyList()),
            Triple("all companions", "none", "run-1:world") to Rolled(Coin(FAIR, emptyList()), below(10, 5, 7, 1)),
            Triple("all companions", "two-headed", "run-2:world") to
                Rolled(Coin(TWO_HEADED, emptyList()), below(10, 9, 7, 9)),
        )

        // When
        val actual = expected.keys.associateWith { (party, chosen, seed) ->
            rolled(seed) { CoinSystem.createRun(RunSetup(settings.getValue(chosen), parties.getValue(party), it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A system that waits on nothing has no decision to give; a system with no turns need not say so.
    @Test
    fun `a system waits on no decision unless it says so`() {
        // Given
        val expected: Decision<Spin, Again>? = null

        // When
        val actual = CoinSystem.nextDecision(Coin(FAIR))

        // Then
        assertEquals(expected, actual)
    }
}
