package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.GameEvent
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.checkResolved
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.testing.d6.D6Check
import com.yonatankarp.reroll.testing.d6.D6Frame
import com.yonatankarp.reroll.testing.d6.GainLuck
import com.yonatankarp.reroll.testing.d6.LuckChanged
import com.yonatankarp.reroll.testing.d6.Risk
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun luckChanged(by: Int) = LuckChanged(ActorId.PLAYER, by)

private fun onTheBank(answer: String) = StoryFrame.ResolveChoice(sceneId("bank"), Option.Id(answer))

/** One check of the bank's resolved by the d6 system: what came of it, and what the dice rolled. */
private class Checked(
    val answer: String,
    val story: String,
    val seed: String,
    val came: Came,
    val rolls: List<Dice.Roll>,
) {
    val name = "$answer @ $story, $seed"
}

private fun checked(
    answer: String,
    story: String,
    seed: String,
    events: List<GameEvent>,
    result: List<StoryEffect<GainLuck>>,
    rolls: List<Dice.Roll>,
) = Checked(answer, story, seed, Came(events, emptyList(), listOf(result)), rolls)

// "a check resolved by the d6 system" rows of oracle-story8.ts, as it prints them for Kotlin.
private val CHECKED = listOf(
    // <checked>
    checked(
        "0", "on the bank", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "0", "on the bank", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "on the bank", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "on the bank", "ford-3", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 2)),
    ),
    checked("0", "on the bank", "ford-4", listOf(checkResolved("hit")), listOf(goto("far")), listOf(Dice.Roll(6, 5))),
    checked(
        "0", "on the bank", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "on the bank", "ford-6", listOf(checkResolved("mixed")), listOf(adjustResource("rope", -1), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "0", "on the bank", "ford-7", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "0", "nowhere", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "0", "nowhere", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "nowhere", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "nowhere", "ford-3", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 2)),
    ),
    checked("0", "nowhere", "ford-4", listOf(checkResolved("hit")), listOf(goto("far")), listOf(Dice.Roll(6, 5))),
    checked(
        "0", "nowhere", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "0", "nowhere", "ford-6", listOf(checkResolved("mixed")), listOf(adjustResource("rope", -1), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "0", "nowhere", "ford-7", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked"), advance("flood", 1)), listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "leap", "on the bank", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "leap", "on the bank", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "on the bank", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "on the bank", "ford-3", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "leap", "on the bank", "ford-4", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 5)),
    ),
    checked(
        "leap", "on the bank", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "on the bank", "ford-6", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "leap", "on the bank", "ford-7", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "1", "on the bank", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "1", "on the bank", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the bank", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the bank", "ford-3", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "1", "on the bank", "ford-4", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 5)),
    ),
    checked(
        "1", "on the bank", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the bank", "ford-6", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "1", "on the bank", "ford-7", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "leap", "soaked", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "leap", "soaked", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "soaked", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "soaked", "ford-3", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "leap", "soaked", "ford-4", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 5)),
    ),
    checked(
        "leap", "soaked", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "leap", "soaked", "ford-6", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "leap", "soaked", "ford-7", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "1", "on the road", "ford-0", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 1)),
    ),
    checked(
        "1", "on the road", "ford-1", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the road", "ford-2", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the road", "ford-3", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    checked(
        "1", "on the road", "ford-4", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 5)),
    ),
    checked(
        "1", "on the road", "ford-5", listOf(NarrativeEvent.GmOpportunity, checkResolved("miss")),
        listOf(setFlag("soaked")), listOf(Dice.Roll(6, 0)),
    ),
    checked(
        "1", "on the road", "ford-6", listOf(checkResolved("hit")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 4)),
    ),
    checked(
        "1", "on the road", "ford-7", listOf(checkResolved("mixed")), listOf(setFlag("dry"), goto("far")),
        listOf(Dice.Roll(6, 2)),
    ),
    // </checked>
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

// "a check as scripted" rows. Wading names each outcome; leaping names the group both hit and mixed are in, written
// after its miss and with its goto first.
private val SCRIPTED = listOf(
    Scripted("0", "hit", WADE, goto("far")),
    Scripted("0", "mixed", WADE, adjustResource("rope", -1), goto("far")),
    Scripted("0", "miss", WADE, setFlag("soaked"), advance("flood")),
    Scripted("leap", "hit", LEAP, setFlag("dry"), goto("far")),
    Scripted("leap", "mixed", LEAP, setFlag("dry"), goto("far")),
    Scripted("leap", "miss", LEAP, setFlag("soaked")),
)

// Every expected value is what runResolveChoice in engine/story/runtime.ts gives for the ford of Ford.kt
// (oracle-story8.ts, the section named in each comment).
class ResolveCheckTest {
    // The d6 system rolls one die for a check and takes one off for a high risk: 5 and up hits, 3 and 4 are mixed,
    // less misses and gives the GM an opportunity. Its events come before the story's own word on how the check
    // came out, and the result named for the outcome, or for a group it is in, waits in one frame, its goto last.
    // The leap is found by its id and by its place alike, and where the story stands changes nothing.
    @Test
    fun aCheckIsRolledByTheRuleSystemAndTheResultNamedForItsOutcomeWaits() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val expected = CHECKED.associate { it.name to (it.came to it.rolls) }

        // When
        val actual = CHECKED.associate { row ->
            val dice = SeededDice(RngState.fromSeed(row.seed))
            val result = ford.run(onTheBank(row.answer), stories.getValue(row.story), d6Rules(), dice)
            row.name to (came(result) to dice.rolls)
        }

        // Then
        assertEquals(expected, actual)
    }

    // "a check as scripted" rows, "0 frames" and "2 frames": `events: [...result.events, checkResolved]` and
    // `frames: [...result.frames, effectsFrame(...)]`, the system's two events and its two frames in the order it
    // gave them. The story rolls nothing itself.
    @Test
    fun whatTheRuleSystemMakesOfACheckComesBeforeTheStorysOwn() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the bank")
        val systems = listOf<List<Frame>>(
            emptyList(),
            listOf(D6Frame.Round(Encounter.Id("x"), emptyList()), D6Frame.Round(Encounter.Id("y"), emptyList())),
        )
        val expected = SCRIPTED.associate { row ->
            row.name to systems.map { frames ->
                Came(
                    listOf(NarrativeEvent.GmOpportunity, luckChanged(-1), checkResolved(row.outcome)),
                    frames,
                    listOf(row.result),
                )
            }
        }

        // When
        val actual = SCRIPTED.associate { row ->
            row.name to systems.map { frames ->
                came(ford.run(onTheBank(row.answer), story, ScriptedRules(row.outcome, frames = frames), LoadedDice()))
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // The `asked` column of the same rows: the check handed over is the choice's own.
    @Test
    fun theRuleSystemIsHandedTheChoicesOwnCheck() {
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

    // "=> fumble" rows: resolveResults throws `No result covers the outcome "fumble"`. Adventure.of sees to it that
    // every outcome of the system's has a result, so only a rule system that answers with an outcome it never
    // declared gets here. The kernel's GameSystem refuses to; the port has no such guard.
    @Test
    fun aCheckThatComesOutAsNothingTheSystemDeclaresHasNoResult() {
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
}
