package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.fixtures.dice.Rolls
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.yaml.content.Content
import kotlin.test.Test
import kotlin.test.assertEquals

private fun slug(text: String) = requireNotNull(Slug.parse(text))
private fun scene(id: String) = Scene.Id(slug(id))
private fun flag(id: String, value: Boolean = true) = StoryEffect.SetFlag(FlagId(slug(id)), value)
private fun frameOf(vararg effects: StoryEffect<GainLuck>) = StoryFrame.ApplyEffects(Effects(effects.toList()))

// What the story does with the parts read from its files: the director picks a beat by the weights written, a
// weight not written being 1; an encounter ends each way as written; a clock sets off each threshold it passes.
class PlayedPartsTest {
    private val adventure: Adventure<GainLuck, HasLuck, D6Check, D6Encounter> = when (
        val content = anAdventure(
            mapOf(
                "scenes.yaml" to "- id: start\n  text: S\n  choices: [{ label: Fight, effects: [{ kind: startEncounter, " +
                    "encounter: e }, { kind: goto, scene: end }] }]\n- { id: end, text: E }\n- { id: x, text: X }\n" +
                    "- { id: y, text: Y }\n- { id: z, text: Z }\n",
                "beats.yaml" to "- { id: b1, scene: x, weight: 3 }\n- { id: b2, scene: y }\n" +
                    "- { id: b3, scene: z, weight: 2, when: { kind: flag, flag: f } }\n",
                "encounters.yaml" to "- { id: e, foes: [a:foe/x], onVictory: [{ kind: setFlag, flag: won }], " +
                    "onDefeat: [{ kind: setFlag, flag: lost }], onFlee: [{ kind: setFlag, flag: fled }] }\n",
                "foes/x.yaml" to "- { id: a:foe/x, name: X, menace: 1 }\n",
                "factions.yaml" to "- { id: f, name: F, goal: G, clocks: [{ id: c, label: L, max: 3, at: [{ value: 1, " +
                    "effects: [{ kind: setFlag, flag: one }] }, { value: 2, effects: [{ kind: setFlag, flag: two, " +
                    "value: false }] }, { value: 3, effects: [{ kind: goto, scene: end }] }] }] }\n",
            ),
        ).read()
    ) {
        is Content.Read -> content.adventures.getValue(PluginId.of("a"))
        is Content.Refused -> error("Refused: ${content.issues}")
    }
    private val atTheStart = adventure.begin().apply(StoryEvent.SceneEntered(scene("start")))

    @Test
    fun `the director picks a beat by the weights written`() {
        // Given
        val expected = listOf<Pair<Pair<List<StoryEvent>, List<StoryFrame<GainLuck>>>, List<Int>>>(
            listOf(StoryEvent.BeatFired(Beat.Id(slug("b1")))) to listOf(StoryFrame.EnterScene(scene("x"))) to listOf(4),
            listOf(StoryEvent.BeatFired(Beat.Id(slug("b1")))) to listOf(StoryFrame.EnterScene(scene("x"))) to listOf(4),
            listOf(StoryEvent.BeatFired(Beat.Id(slug("b2")))) to listOf(StoryFrame.EnterScene(scene("y"))) to listOf(4),
        )

        // When
        val actual = listOf(0, 2, 3).map { roll ->
            val dice = Rolls(roll)
            val result = adventure.run(StoryFrame.Director, atTheStart, Luck(0), dice)
            result.events to result.frames to dice.asked
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter ends each way as its file says`() {
        // Given
        val outcomes = listOf(Encounter.Outcome.Victory, Encounter.Outcome.Defeat, Encounter.Outcome.Flee)
        val expected = listOf(
            listOf(frameOf(flag("won"), StoryEffect.Goto(scene("end")))),
            listOf(frameOf(flag("lost"))),
            listOf(frameOf(flag("fled"))),
        )
        val waiting = StoryFrame.AfterEncounter(Encounter.Id("e"), listOf(StoryEffect.Goto(scene("end"))))

        // When
        val actual = outcomes.map { outcome ->
            val ended = atTheStart.apply(NarrativeEvent.EncounterEnded(Encounter.Id("e"), outcome))
            adventure.run(waiting, ended, Luck(0), Rolls(0)).frames
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a clock sets off each threshold it passes as its file says`() {
        // Given
        val expected: Pair<List<StoryEvent>, List<StoryFrame<GainLuck>>> =
            listOf(StoryEvent.ClockAdvanced(Clock.Id(slug("c")), 2)) to listOf(frameOf(flag("one"), flag("two", false)))

        // When
        val advance = frameOf(StoryEffect.AdvanceClock(Clock.Id(slug("c")), 2))
        val result = adventure.run(advance, atTheStart, Luck(0), Rolls(0))
        val actual = result.events to result.frames

        // Then
        assertEquals(expected, actual)
    }
}
