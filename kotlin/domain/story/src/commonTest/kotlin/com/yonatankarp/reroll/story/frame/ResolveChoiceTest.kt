package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.Option
import com.yonatankarp.reroll.story.fixtures.Came
import com.yonatankarp.reroll.story.fixtures.adjustAttitude
import com.yonatankarp.reroll.story.fixtures.adjustResource
import com.yonatankarp.reroll.story.fixtures.advance
import com.yonatankarp.reroll.story.fixtures.came
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.gatehouse
import com.yonatankarp.reroll.story.fixtures.gatehouseStories
import com.yonatankarp.reroll.story.fixtures.goto
import com.yonatankarp.reroll.story.fixtures.refusal
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.plot.StoryEffect
import com.yonatankarp.reroll.testing.d6.GainLuck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private fun answer(scene: String, answer: String) = StoryFrame.ResolveChoice(sceneId(scene), Option.Id(answer))

/** A choice made: nothing has happened yet, and its effects wait in one frame. */
private fun waiting(vararg effects: StoryEffect<GainLuck>) = Came(emptyList(), emptyList(), listOf(effects.toList()))

// Every expected value is what runResolveChoice in engine/story/runtime.ts gives for the gatehouse of Gatehouse.kt
// ("resolving a choice" rows of oracle-story7b.ts, each named `scene "answer" @ story`).
class ResolveChoiceTest {
    // A choice is found by its own id, or by its place among all the scene's choices, whether or not it has an id
    // and whether or not it is open: the decision is what refuses an answer that was not on offer. Zeros before a
    // place change nothing. Where the story stands, and whether it has ended, changes nothing either. Prying
    // writes its goto first, and the frame holds it last. Climbing writes two gotos among three other effects: the
    // others keep the order written, and only the last goto follows them.
    @Test
    fun anAnswerNamesAChoiceByItsIdOrItsPlace() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val knock = waiting(setFlag("knocked"), goto("yard"))
        val pry = waiting(adjustResource("oil", -1), goto("yard"))
        val wait = waiting(advance("dread"))
        val pray = waiting(system(GainLuck(1)))
        val toTheRoad = waiting(goto("road"))
        val climb = waiting(setFlag("climbed"), setFlag("seen"), adjustAttitude("crow"), goto("gate"))
        val expected = mapOf(
            Triple("gate", "0", "nowhere") to knock,
            Triple("gate", "0", "at the gate") to knock,
            Triple("gate", "0", "ended at the gate") to knock,
            Triple("gate", "1", "at the gate") to pry,
            Triple("gate", "1", "oil 1") to pry,
            Triple("gate", "pry", "nowhere") to pry,
            Triple("gate", "pry", "at the gate") to pry,
            Triple("gate", "pry", "oil 1") to pry,
            Triple("gate", "pry", "ended at the gate") to pry,
            Triple("gate", "2", "at the gate") to wait,
            Triple("gate", "2", "back at the gate, lit") to wait,
            Triple("gate", "3", "at the gate") to pray,
            Triple("gate", "pray", "at the gate") to pray,
            Triple("gate", "pray", "in the yard") to pray,
            Triple("gate", "5", "at the gate") to toTheRoad,
            Triple("gate", "5", "on the road") to toTheRoad,
            Triple("gate", "leave", "at the gate") to toTheRoad,
            Triple("gate", "leave", "ended on the road") to toTheRoad,
            Triple("gate", "00", "at the gate") to knock,
            Triple("gate", "01", "at the gate") to pry,
            Triple("gate", "005", "at the gate") to toTheRoad,
            Triple("yard", "0", "in the yard") to toTheRoad,
            Triple("yard", "0", "at the gate") to toTheRoad,
            Triple("yard", "1", "in the yard") to toTheRoad,
            Triple("yard", "dig", "in the yard") to toTheRoad,
            Triple("yard", "dig", "in the yard, lit, gold") to toTheRoad,
            Triple("yard", "2", "in the yard") to climb,
            Triple("yard", "2", "at the gate") to climb,
        )

        // When
        val actual = expected.keys.associateWith { (scene, answer, story) ->
            came(gatehouse.run(answer(scene, answer), stories.getValue(story), d6Rules()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The THROWS rows: a place past the last choice, however long the number; anything that is not digits and no
    // choice's id in the scene asked about, though an id be part of it or it part of an id; another scene's id; an
    // ending, which has no choice at all; and a scene the adventure lacks. \d in TypeScript's /^\d+$/ is an ASCII
    // digit, so the Arabic-Indic one is no place.
    @Test
    fun anAnswerThatNamesNoChoiceOfTheSceneIsRefused() {
        // Given
        val gatehouse = gatehouse()
        val stories = gatehouseStories()
        val expected = mapOf(
            Triple("gate", "6", "at the gate") to "Unknown choice 6",
            Triple("gate", "6", "everything open") to "Unknown choice 6",
            Triple("gate", "99999999999999999999", "at the gate") to "Unknown choice 99999999999999999999",
            Triple("gate", "4294967296", "at the gate") to "Unknown choice 4294967296",
            Triple("gate", "-1", "at the gate") to "Unknown choice -1",
            Triple("gate", "+1", "at the gate") to "Unknown choice +1",
            Triple("gate", "1.0", "at the gate") to "Unknown choice 1.0",
            Triple("gate", " 1", "at the gate") to "Unknown choice  1",
            Triple("gate", "1e0", "at the gate") to "Unknown choice 1e0",
            Triple("gate", "١", "at the gate") to "Unknown choice ١",
            Triple("gate", "knock", "at the gate") to "Unknown choice knock",
            Triple("gate", "knock", "nowhere") to "Unknown choice knock",
            Triple("gate", "PRY", "at the gate") to "Unknown choice PRY",
            Triple("gate", "dig", "at the gate") to "Unknown choice dig",
            Triple("gate", "prying", "at the gate") to "Unknown choice prying",
            Triple("gate", "pr", "at the gate") to "Unknown choice pr",
            Triple("gate", "re-pry", "at the gate") to "Unknown choice re-pry",
            Triple("yard", "3", "in the yard") to "Unknown choice 3",
            Triple("yard", "pry", "in the yard") to "Unknown choice pry",
            Triple("road", "0", "on the road") to "Unknown choice 0",
            Triple("road", "0", "at the gate") to "Unknown choice 0",
            Triple("road", "leave", "on the road") to "Unknown choice leave",
            Triple("cave", "0", "at the gate") to "Unknown scene cave",
            Triple("cave", "0", "lost") to "Unknown scene cave",
        )

        // When
        val actual = expected.keys.associateWith { (scene, answer, story) ->
            refusal { gatehouse.run(answer(scene, answer), stories.getValue(story), d6Rules()) }
        }

        // Then
        assertEquals(expected, actual)
    }

    // `gate "4"` rows: runResolveChoice has the rule system resolve the check, which the story can't do until
    // checks are built (slice 8). Until then the answer stops the run, so no story carries on as if the check had
    // come out one way or had not been asked for.
    @Test
    fun resolvingACheckStopsTheRunRatherThanSkippingIt() {
        // Given
        val gatehouse = gatehouse()
        val stories = listOf("at the gate", "knocked").map(gatehouseStories()::getValue)
        val expected = List(2) {
            "An operation is not implemented: Resolving a check hands over to the rule system: slice 8"
        }

        // When
        val actual = stories.map { story ->
            assertFailsWith<NotImplementedError> { gatehouse.run(answer("gate", "4"), story, d6Rules()) }.message
        }

        // Then
        assertEquals(expected, actual)
    }
}
