package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.ScriptedRules
import com.yonatankarp.reroll.story.fixtures.d6Encounter
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.encounterStarted
import com.yonatankarp.reroll.story.fixtures.ford
import com.yonatankarp.reroll.story.fixtures.fordStories
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.start
import com.yonatankarp.reroll.story.fixtures.toldEnded
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.StoryEffect
import kotlin.test.Test
import kotlin.test.assertEquals

private val AFTER = listOf(setFlag("after"), setFlag("later"))
private val NOTHING = emptyList<StoryEffect<Nothing>>()

/** What comes of starting [encounter], with [then] still to happen, where the ford's [story] stands. */
private fun starting(encounter: String, story: String, then: List<StoryEffect<Nothing>> = NOTHING): Came = came(
    ford().run(
        StoryFrame.ApplyEffects(Effects(listOf(start(encounter)) + then)), fordStories().getValue(story), d6Rules(),
        LoadedDice(),
    ),
)

/** The d6 system's part in a start: the encounter has started, and its first round is against the one foe. */
private fun begun(encounter: String) = Made(
    listOf(encounterStarted(encounter)),
    listOf(Wanted.Run(D6Frame.Round(Encounter.Id(encounter), d6Encounter(encounter, foe = encounter).foes))),
)

/** The encounter begun and the story waiting for its end, [rest] with it. */
private fun waitingFor(encounter: String, rest: List<StoryEffect<Nothing>> = NOTHING) =
    Came(begun(encounter), emptyList(), listOf(StoryFrame.AfterEncounter(Encounter.Id(encounter), rest)))

// An encounter started at the ford. The rats have nothing planned, the keeper a victory, the wolves a defeat, the
// ghost a flight and the mob all three. The bank's every choice has a condition, and "shut in" is the story that
// closes them all but the one the player's luck opens; the road ends the story; "lost" stands in a cave the ford
// does not have.
class StartEncounterTest {
    @Test
    fun `the story waits for the end of an encounter the party can flee`() {
        // Given
        val expected = waitingFor("rats")

        // When
        val actual = starting("rats", "on the bank")

        // Then
        assertEquals(expected, actual)
    }

    // The keeper's victory before the story stands anywhere, the wolves' defeat on the road, the ghost's flight and
    // the mob's three ends with the party shut in: none can be fled back into the scene.
    @Test
    fun `the story waits for an end the adventure planned`() {
        // Given
        val expected = mapOf(
            ("keeper" to "nowhere") to waitingFor("keeper"),
            ("wolves" to "on the road") to waitingFor("wolves"),
            ("ghost" to "shut in") to waitingFor("ghost"),
            ("mob" to "shut in") to waitingFor("mob"),
        )

        // When
        val actual = expected.keys.associateWith { (encounter, story) -> starting(encounter, story) }

        // Then
        assertEquals(expected, actual)
    }

    // The rule system's frames are all that is left.
    @Test
    fun `the story has no say in the end of an encounter with nothing planned that cannot be fled`() {
        // Given
        val over = Came(begun("rats"), emptyList(), emptyList())
        val expected = mapOf("nowhere" to over, "on the road" to over, "shut in" to over)

        // When
        val actual = expected.keys.associateWith { story -> starting("rats", story) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what the choice still had to do waits for the end with the story in the order written`() {
        // Given
        val expected = mapOf(
            ("rats" to "on the bank") to waitingFor("rats", AFTER),
            ("keeper" to "nowhere") to waitingFor("keeper", AFTER),
            ("mob" to "on the far bank") to waitingFor("mob", AFTER),
        )

        // When
        val actual = expected.keys.associateWith { (encounter, story) -> starting(encounter, story, AFTER) }

        // Then
        assertEquals(expected, actual)
    }

    // It happens next, once the rule system's frames have run.
    @Test
    fun `what the choice still had to do waits for nothing where the story has no say in the end`() {
        // Given
        val expected = Came(begun("rats"), emptyList(), listOf(frameOf(AFTER)))

        // When
        val actual = starting("rats", "nowhere", AFTER)

        // Then
        assertEquals(expected, actual)
    }

    // The rats and the mob, each won and fled, on the far bank, with no blow and with the player's luck changed
    // between the start and the end. What the system made of the start is handed on as it came: its events, its own
    // among those every system shares, and what it asked for (a round, a wait on its cost decision, another round),
    // each in the order it gave them. Beside it stands only the story's wait for the encounter's end. Which of the
    // two goes first is not the story's to say and is not seen here.
    @Test
    fun `what the rule system makes of the start of an encounter is handed on whole beside the storys wait`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the far bank")
        val fights = listOf("rats", "mob").flatMap { encounter ->
            listOf(Encounter.Outcome.Victory, Encounter.Outcome.Flee).flatMap { outcome ->
                listOf(null, -1, 2).map { Triple(encounter, outcome, it) }
            }
        }
        val between = mapOf(
            null to emptyList(),
            -1 to listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, -1))),
            2 to listOf(Occurrence.Own(LuckChanged(ActorId.PLAYER, 2))),
        )
        val expected = fights.map { (encounter, outcome, blow) ->
            val events = listOf(encounterStarted(encounter)) + between.getValue(blow) + toldEnded(encounter, outcome)
            val wait = listOf(StoryFrame.AfterEncounter(Encounter.Id(encounter), AFTER))
            listOf(
                Came(Made(events, emptyList()), emptyList(), wait),
                Came(Made(events, ROUND_ASK_ROUND_CAME), emptyList(), wait),
            )
        }

        // When
        val actual = fights.map { (encounter, outcome, blow) ->
            val frame = StoryFrame.ApplyEffects(Effects(listOf(start(encounter)) + AFTER))
            listOf(emptyList(), ROUND_ASK_ROUND).map {
                came(ford.run(frame, story, ScriptedRules("hit", outcome, next = it, blow = blow), LoadedDice()))
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    // An adventure that starts an encounter it lacks is never built, so only a frame from elsewhere can ask this.
    @Test
    fun `an effect can only start an encounter the adventure has`() {
        // Given
        val ford = ford()
        val stories = fordStories()
        val from = listOf("nowhere", "on the bank", "shut in", "on the far bank", "on the road", "lost")
        val frame = StoryFrame.ApplyEffects(Effects(listOf(start("bandits")) + AFTER))
        val expected = List(6) { "Unknown encounter bandits" }

        // When
        val actual = from.map { refusal { ford.run(frame, stories.getValue(it), d6Rules(), LoadedDice()) } }

        // Then
        assertEquals(expected, actual)
    }

    // Part of an id, an id with more after it, and an id in capitals name no encounter. The effect takes any id, a
    // slug or not, so the last one is unknown like the others.
    @Test
    fun `an encounter is started by its exact id`() {
        // Given
        val ford = ford()
        val story = fordStories().getValue("on the far bank")
        val expected = mapOf(
            "rat" to "Unknown encounter rat",
            "mob-" to "Unknown encounter mob-",
            "MOB" to "Unknown encounter MOB",
        )

        // When
        val actual = expected.keys.associateWith {
            refusal { ford.run(StoryFrame.ApplyEffects(effects(start(it))), story, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // Whether the party can flee is asked of the scene the story stands in, unless the adventure
    // wrote a flight of its own. A story never refuses an event, so it can stand where the adventure has no scene:
    // there the scene is unknown, but not for the ghost or the mob.
    @Test
    fun `a story that stands in a scene the adventure lacks can only start an encounter with a flight of its own`() {
        // Given
        val ford = ford()
        val lost = fordStories().getValue("lost")
        val encounters = listOf("rats", "keeper", "wolves", "ghost", "mob")
        val expected = listOf("Unknown scene cave", "Unknown scene cave", "Unknown scene cave", null, null)

        // When
        val actual = encounters.map {
            refusal { ford.run(StoryFrame.ApplyEffects(effects(start(it))), lost, d6Rules(), LoadedDice()) }
        }

        // Then
        assertEquals(expected, actual)
    }
}
