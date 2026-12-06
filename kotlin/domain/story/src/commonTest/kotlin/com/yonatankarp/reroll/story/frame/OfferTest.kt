package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.clockAdvanced
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.flagSet
import com.yonatankarp.reroll.story.fixtures.gatehouse
import com.yonatankarp.reroll.story.fixtures.gatehouseStories
import com.yonatankarp.reroll.story.fixtures.log
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.resourceAdjusted
import com.yonatankarp.reroll.story.fixtures.sceneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val SHUT = "The gate is shut."
private const val LAMPLIGHT = "Lamplight shows the latch."
private const val SCRAPES = "Something scrapes behind the gate."
private const val GIVES = "The latch gives a little."

private val KNOCK = "0" to "Knock"
private val PRY = "pry" to "Pry it open"
private val WAIT = "2" to "Wait for dusk"
private val PRAY = "pray" to "Trust your luck"
private val FORCE = "4" to "Force the lock"
private val LEAVE = "leave" to "Turn back"
private val CROSS = "0" to "Cross the yard"
private val DIG = "dig" to "Cross the yard"

private fun atTheGate(prompt: String, vararg options: Pair<String, String>) =
    Offered("scene:gate", ActorId.PLAYER, prompt, options.toList())

private fun inTheYard(vararg options: Pair<String, String>) =
    Offered("scene:yard", ActorId.PLAYER, "The yard is dark.", options.toList())

// Every expected value is what storyDecision in engine/story/runtime.ts gives for the gatehouse of Gatehouse.kt
// where the story of that name stands (oracle-story7b.ts, the section named in each comment).
class OfferTest {
    // "the decision a scene offers" rows (tests/engine.test.ts "hides a choice whose condition fails", "reports a
    // dead end when every choice is hidden", "scene text variants"). A choice is known by its own id or else by its
    // place among all the scene's choices, open or not; the text is the first other text whose condition holds; a
    // story that has ended is asked like any other, for only the run's loop knows not to.
    @Test
    fun `a scene offers each choice whose condition holds in the order written`() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories() - "nowhere" - "lost"
        val expected = mapOf(
            "at the gate" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "lit" to atTheGate(LAMPLIGHT, KNOCK, PRY, LEAVE),
            "lit, then put out" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "back at the gate" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "back at the gate, lit" to atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, LEAVE),
            "oil 2" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "oil 1" to atTheGate(SHUT, KNOCK, LEAVE),
            "dread 1" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "dread 2" to atTheGate(SCRAPES, KNOCK, PRY, LEAVE),
            "lit, dread 2" to atTheGate(LAMPLIGHT, KNOCK, PRY, LEAVE),
            "befriended" to atTheGate(SHUT, KNOCK, PRY, FORCE, LEAVE),
            "knocked" to atTheGate(SHUT, KNOCK, PRY, FORCE, LEAVE),
            "everything open" to atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, FORCE, LEAVE),
            "everything shut but two" to atTheGate(SHUT, KNOCK, LEAVE),
            "ended at the gate" to atTheGate(SHUT, KNOCK, PRY, LEAVE),
            "in the yard" to StoryDecision.DeadEnd,
            "in the yard, lit" to inTheYard(CROSS),
            "in the yard, gold" to inTheYard(DIG),
            "in the yard, lit, gold" to inTheYard(CROSS, DIG),
            "ended in the yard" to StoryDecision.DeadEnd,
            "on the road" to StoryDecision.Ending,
            "on the road, lit" to StoryDecision.Ending,
            "ended on the road" to StoryDecision.Ending,
        )

        // When
        val actual = stories.mapValues { (_, story) -> offered(gatehouse.offer(story, d6Rules())) }

        // Then
        assertEquals(expected, actual)
    }

    // "... by the player's luck" rows: the choice that asks for luck of 1 and the text that asks for 2, with no luck
    // on record and with 0 to 3, where nothing else holds, where an earlier text holds, where a later one does,
    // and with every other choice open or shut.
    @Test
    fun `what only the rule system knows opens a choice and picks a text`() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val lucks = listOf(null, 0, 1, 2, 3)
        val expected = mapOf(
            "at the gate" to listOf(
                atTheGate(SHUT, KNOCK, PRY, LEAVE),
                atTheGate(SHUT, KNOCK, PRY, LEAVE),
                atTheGate(SHUT, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(GIVES, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(GIVES, KNOCK, PRY, PRAY, LEAVE),
            ),
            "lit" to listOf(
                atTheGate(LAMPLIGHT, KNOCK, PRY, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, PRAY, LEAVE),
            ),
            "dread 2" to listOf(
                atTheGate(SCRAPES, KNOCK, PRY, LEAVE),
                atTheGate(SCRAPES, KNOCK, PRY, LEAVE),
                atTheGate(SCRAPES, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(SCRAPES, KNOCK, PRY, PRAY, LEAVE),
                atTheGate(SCRAPES, KNOCK, PRY, PRAY, LEAVE),
            ),
            "everything open" to listOf(
                atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, FORCE, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, FORCE, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, PRAY, FORCE, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, PRAY, FORCE, LEAVE),
                atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, PRAY, FORCE, LEAVE),
            ),
            "everything shut but two" to listOf(
                atTheGate(SHUT, KNOCK, LEAVE),
                atTheGate(SHUT, KNOCK, LEAVE),
                atTheGate(SHUT, KNOCK, PRAY, LEAVE),
                atTheGate(GIVES, KNOCK, PRAY, LEAVE),
                atTheGate(GIVES, KNOCK, PRAY, LEAVE),
            ),
        )

        // When
        val actual = expected.keys.associateWith { story ->
            lucks.map { luck -> offered(gatehouse.offer(stories.getValue(story), d6Rules(luck))) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // "nowhere" row: storyDecision throws `The run has no current scene`.
    @Test
    fun `a story that stands nowhere offers nothing`() {
        // Given
        val gatehouse = gatehouse()
        val nowhere = gatehouseStories().getValue("nowhere")
        val expected = "The run has no current scene"

        // When
        val actual = assertFailsWith<IllegalStateException> { gatehouse.offer(nowhere, d6Rules()) }.message

        // Then
        assertEquals(expected, actual)
    }

    // "lost" row: findScene throws `Unknown scene cave`. A story never refuses an event, so it can stand where the
    // adventure has no scene.
    @Test
    fun `a story that stands in a scene the adventure lacks offers nothing`() {
        // Given
        val gatehouse = gatehouse()
        val lost = gatehouseStories().getValue("lost")
        val expected = "Unknown scene cave"

        // When
        val actual = refusal { gatehouse.offer(lost, d6Rules()) }

        // Then
        assertEquals(expected, actual)
    }

    // The `resolve(gate)` and `resolve(yard)` every decision row ends in: storyDecision's resume is a
    // story:resolveChoice frame holding the scene, and the answer is written into it (engine/run/turn.ts). It comes
    // back as the story's own frame, with no type test.
    @Test
    fun `an answer comes back as the scene and the option chosen`() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val asked = listOf(
            "everything open" to listOf("0", "pry", "2", "pray", "4", "leave"),
            "in the yard, lit, gold" to listOf("0", "dig"),
        )
        val expected: List<List<StoryFrame.ResolveChoice>> = listOf(
            listOf("0", "pry", "2", "pray", "4", "leave")
                .map { StoryFrame.ResolveChoice(sceneId("gate"), Option.Id(it)) },
            listOf("0", "dig").map { StoryFrame.ResolveChoice(sceneId("yard"), Option.Id(it)) },
        )

        // When
        val actual = asked.map { (story, answers) ->
            val decision = when (val offer = gatehouse.offer(stories.getValue(story), d6Rules(1))) {
                is StoryDecision.Asked -> offer.decision
                StoryDecision.Ending, StoryDecision.DeadEnd -> error("Nothing is asked at $story")
            }
            answers.map { decision.answered(Option.Id(it)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // A rule the Kotlin design adds. A decision's resume can be read by whoever holds the decision, so the scene's
    // resume makes a frame only for a choice that was on offer: a closed choice by its id or by its place, first,
    // between and last among the scene's choices, and an answer that names no choice at all, are refused. In
    // TypeScript the resume is a frame anyone may push, and step() is what refuses an answer (engine/run/turn.ts).
    // The open choices are the "the decision a scene offers" rows.
    @Test
    fun `the resume of a scenes decision makes a frame only for a choice on offer`() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val open = listOf(
            Triple("at the gate", "gate", listOf("0", "pry", "leave")),
            Triple("oil 1", "gate", listOf("0", "leave")),
            Triple("in the yard, gold", "yard", listOf("dig")),
            Triple("in the yard, lit", "yard", listOf("0")),
        )
        val shut = listOf(
            Triple("at the gate", "gate", listOf("2", "pray", "4", "5", "zzz", "Pry")),
            Triple("oil 1", "gate", listOf("pry", "1")),
            Triple("in the yard, gold", "yard", listOf("0", "2")),
            Triple("in the yard, lit", "yard", listOf("dig", "1", "2")),
        )
        val expected = open.map { (_, scene, answers) ->
            answers.map { StoryFrame.ResolveChoice(sceneId(scene), Option.Id(it)) }
        }
        val expectedRefusals = shut.map { (_, scene, answers) ->
            answers.map { "Scene $scene does not offer \"$it\"" }
        }
        val resumeAt = { story: String ->
            when (val offer = gatehouse.offer(stories.getValue(story), d6Rules())) {
                is StoryDecision.Asked -> offer.decision.resume
                StoryDecision.Ending, StoryDecision.DeadEnd -> error("Nothing is asked at $story")
            }
        }

        // When
        val actual = open.map { (story, _, answers) -> answers.map { resumeAt(story).answered(Option.Id(it)) } }
        val actualRefusals = shut.map { (story, _, answers) ->
            answers.map { answer ->
                assertFailsWith<IllegalArgumentException> { resumeAt(story).answered(Option.Id(answer)) }.message
            }
        }

        // Then
        assertEquals(expected, actual)
        assertEquals(expectedRefusals, actualRefusals)
    }

    // "asked, answered, asked again" rows: what the run's loop does with the story, from the decision through the
    // frame it resumes into and every frame after, to the next decision. Knocking leaves the party in the dark yard
    // with no way on; waiting moves a clock that stops at 3, and the gate reads the same while the lamp is lit.
    @Test
    fun `an answer runs its choice and the story asks again from where that left it`() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val oilSpent = resourceAdjusted("oil", 2)
        val waiting = atTheGate(LAMPLIGHT, KNOCK, PRY, WAIT, LEAVE)
        val trails = mapOf(
            "knock, then stuck in the dark" to ("at the gate" to listOf("0")),
            "pry" to ("at the gate" to listOf("pry")),
            "wait for dusk past the clock's end, then go" to
                ("back at the gate, lit" to listOf("2", "2", "2", "2", "0", "0")),
            "lit all the way home" to ("lit" to listOf("pry", "0")),
            "dig out" to ("in the yard, lit, gold" to listOf("dig")),
        )
        val expected = mapOf(
            "knock, then stuck in the dark" to
                listOf(Turn(log(flagSet("knocked", true), entered("yard")), StoryDecision.DeadEnd)),
            "pry" to listOf(Turn(log(oilSpent, entered("yard")), StoryDecision.DeadEnd)),
            "wait for dusk past the clock's end, then go" to listOf(
                Turn(log(clockAdvanced("dread", 1)), waiting),
                Turn(log(clockAdvanced("dread", 2)), waiting),
                Turn(log(clockAdvanced("dread", 3)), waiting),
                Turn(log(clockAdvanced("dread", 3)), waiting),
                Turn(log(flagSet("knocked", true), entered("yard")), inTheYard(CROSS)),
                Turn(log(entered("road")), StoryDecision.Ending),
            ),
            "lit all the way home" to listOf(
                Turn(log(oilSpent, entered("yard")), inTheYard(CROSS)),
                Turn(log(entered("road")), StoryDecision.Ending),
            ),
            "dig out" to listOf(Turn(log(entered("road")), StoryDecision.Ending)),
        )

        // When
        val actual = trails.mapValues { (_, trail) ->
            gatehouse.answering(stories.getValue(trail.first), d6Rules(), LoadedDice(), trail.second)
        }

        // Then
        assertEquals(expected, actual)
    }
}
