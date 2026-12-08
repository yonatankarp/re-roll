package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.Risk
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.story.fixtures.GM_OPPORTUNITY
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.checkResolved
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.luckChanged
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.scene.StoryEffect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun onTheBank(answer: String) = StoryFrame.ResolveChoice(sceneId("bank"), Option.Id(answer))

/** A check of the bank's as the d6 system resolved it: what came of it, and each roll of the dice. */
private data class Checked(val came: Came, val rolls: List<Dice.Roll>)

/** The bank's choice [answer] names, resolved by the d6 system with dice of [seed], where the ford's [story] stands. */
private fun checked(answer: String, story: String, seed: String): Checked {
    val dice = SeededDice(RngState.fromSeed(seed))
    val result = ford().run(onTheBank(answer), fordStories().getValue(story), d6Rules(), dice)
    return Checked(came(result), dice.rolls)
}

/**
 * A check that came out as [outcome] on one die that rolled [roll] below six: the story's own word on the outcome
 * after what the rule system told, and [result] waiting in one frame.
 */
private fun rolled(
    roll: Int,
    outcome: String,
    vararg result: StoryEffect<GainLuck>,
    told: List<Occurrence<SystemEvent>> = emptyList(),
) = Checked(
    Came(Made(told, emptyList()), listOf(checkResolved(outcome)), listOf(frameOf(result.toList()))),
    listOf(Dice.Roll(6, roll)),
)

/** What the rule system said of a check, scripted: the outcome, and the result that waits for it. */
private class Scripted(
    val answer: String,
    val outcome: String,
    val asked: D6Check,
    vararg result: StoryEffect<GainLuck>,
) {
    val result = result.toList()
    val name = "$answer => $outcome"
}

private val WADE = D6Check(Risk.High)
private val LEAP = D6Check(Risk.Low)

// The outcomes a rule system is scripted to give. Wading names each outcome; leaping names the group both hit and
// mixed are in, written after its miss and with its goto first.
private val SCRIPTED = listOf(
    Scripted("0", "hit", WADE, goto("far")),
    Scripted("0", "mixed", WADE, adjustResource("rope", -1), goto("far")),
    Scripted("0", "miss", WADE, setFlag("soaked"), advance("flood")),
    Scripted("leap", "hit", LEAP, setFlag("dry"), goto("far")),
    Scripted("leap", "mixed", LEAP, setFlag("dry"), goto("far")),
    Scripted("leap", "miss", LEAP, setFlag("soaked")),
)

// Every expected value is what resolving a choice that is a check gives for the ford of Ford.kt.
class ResolveCheckTest {
    // The d6 system rolls one die for a check: 5 and up hits, 3 and 4 are mixed, less misses and gives the GM an
    // opportunity. A high risk, as wading is, takes one off the die. What the system told comes before the story's
    // own word on how the check came out. Wading names a result for each outcome and is answered by its place.
    @Test
    fun `a check is rolled by the rule system and the result named for its outcome waits`() {
        // Given
        val expected = mapOf(
            "ford-4" to rolled(5, "hit", goto("far")),
            "ford-6" to rolled(4, "mixed", adjustResource("rope", -1), goto("far")),
            "ford-0" to rolled(1, "miss", setFlag("soaked"), advance("flood", 1), told = listOf(GM_OPPORTUNITY)),
        )

        // When
        val actual = expected.keys.associateWith { seed -> checked("0", "on the bank", seed) }

        // Then
        assertEquals(expected, actual)
    }

    // The leap names one result for a miss and one for the group that a hit and a mixed outcome are both in, written
    // with its goto first. It is answered by its id.
    @Test
    fun `a result named for a group waits for every outcome in the group with its goto last`() {
        // Given
        val expected = mapOf(
            "ford-4" to rolled(5, "hit", setFlag("dry"), goto("far")),
            "ford-3" to rolled(2, "mixed", setFlag("dry"), goto("far")),
            "ford-0" to rolled(1, "miss", setFlag("soaked"), told = listOf(GM_OPPORTUNITY)),
        )

        // When
        val actual = expected.keys.associateWith { seed -> checked("leap", "on the bank", seed) }

        // Then
        assertEquals(expected, actual)
    }

    // The wade's risk is high and the leap's low, so the roll that is mixed for the leap misses for the wade, and
    // the one that hits for the leap is mixed for the wade.
    @Test
    fun `the same roll comes out by the risk of the check each choice holds`() {
        // Given
        val missed = listOf(GM_OPPORTUNITY)
        val expected = mapOf(
            ("0" to "ford-3") to rolled(2, "miss", setFlag("soaked"), advance("flood", 1), told = missed),
            ("leap" to "ford-3") to rolled(2, "mixed", setFlag("dry"), goto("far")),
            ("0" to "ford-6") to rolled(4, "mixed", adjustResource("rope", -1), goto("far")),
            ("leap" to "ford-6") to rolled(4, "hit", setFlag("dry"), goto("far")),
        )

        // When
        val actual = expected.keys.associateWith { (answer, seed) -> checked(answer, "on the bank", seed) }

        // Then
        assertEquals(expected, actual)
    }

    // Before the story stands anywhere, with the party soaked, which closes the leap, and from the road: the frame
    // names the bank, and a choice answered is resolved whatever the story has come to since it was offered.
    @Test
    fun `where the story stands changes nothing of how a check is resolved`() {
        // Given
        val expected = mapOf(
            ("0" to "nowhere") to rolled(5, "hit", goto("far")),
            ("leap" to "soaked") to rolled(5, "hit", setFlag("dry"), goto("far")),
            ("leap" to "on the road") to rolled(5, "hit", setFlag("dry"), goto("far")),
        )

        // When
        val actual = expected.keys.associateWith { (answer, story) -> checked(answer, story, "ford-4") }

        // Then
        assertEquals(expected, actual)
    }

    // What the system made of the check is handed on as it came: its two events and what it asked for (a round, a
    // wait on its cost decision, another round), each in the order it gave them. Beside it stand only the story's own
    // event, the outcome, and its own frame, the result named for it. Which of the two goes first is not the story's
    // to say and is not seen here. The story rolls nothing itself.
    @Test
    fun `what the rule system makes of a check is handed on whole beside the storys own event and frame`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the bank")
        val systems = listOf(emptyList(), ROUND_ASK_ROUND)
        val expected = SCRIPTED.associate { row ->
            row.name to listOf(emptyList(), ROUND_ASK_ROUND_CAME).map { frames ->
                Came(
                    Made(listOf(GM_OPPORTUNITY, luckChanged(-1)), frames),
                    listOf(checkResolved(row.outcome)),
                    listOf(frameOf(row.result)),
                )
            }
        }

        // When
        val actual = SCRIPTED.associate { row ->
            row.name to systems.map { next ->
                came(ford.run(onTheBank(row.answer), story, ScriptedRules(row.outcome, next = next), LoadedDice()))
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The check handed over is the choice's own, whatever comes of it.
    @Test
    fun `the rule system is handed the choices own check`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the bank")
        val expected = SCRIPTED.associate { it.name to listOf(it.asked) }

        // When
        val actual = SCRIPTED.associate { row ->
            val rules = ScriptedRules(row.outcome)
            ford.run(onTheBank(row.answer), story, rules, LoadedDice())
            row.name to rules.checks
        }

        // Then
        assertEquals(expected, actual)
    }

    // A check that comes out as "fumble", which the system never declared. Adventure.of sees to it that every
    // outcome of the system's has a result, so only a rule system that answers with an outcome it never declared
    // gets here. The kernel's GameSystem refuses to answer so; rules that stand in for one in a test can.
    @Test
    fun `a check that comes out as nothing the system declares has no result`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the bank")
        val answers = listOf("0", "leap")
        val expected = List(2) { "No result covers the outcome \"fumble\"" }

        // When
        val actual = answers.map { answer ->
            assertFailsWith<IllegalStateException> {
                ford.run(onTheBank(answer), story, ScriptedRules("fumble"), LoadedDice())
            }.message
        }

        // Then
        assertEquals(expected, actual)
    }

    // The place of a check that has an id names nothing, as for any choice with one (ResolveChoiceTest, a deliberate
    // difference whose expected value is the rule's own): the leap is the bank's second choice. No die is drawn.
    @Test
    fun `the place of a check that has an id is refused before any die is drawn`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val noRolls = emptyList<Int>()
        val expected = mapOf(
            ("1" to "on the bank") to ("Unknown choice 1" to noRolls),
            ("1" to "soaked") to ("Unknown choice 1" to noRolls),
            ("01" to "on the bank") to ("Unknown choice 01" to noRolls),
        )

        // When
        val actual = expected.keys.associateWith { (place, story) ->
            val dice = LoadedDice()
            val message = assertFailsWith<IllegalArgumentException> {
                ford.run(onTheBank(place), stories.getValue(story), d6Rules(), dice)
            }.message
            message to dice.asked
        }

        // Then
        assertEquals<Map<Pair<String, String>, Pair<String?, List<Int>>>>(expected, actual)
    }
}
