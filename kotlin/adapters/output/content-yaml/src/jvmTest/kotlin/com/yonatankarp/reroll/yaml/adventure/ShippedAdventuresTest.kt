package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.selection.Selection
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.frame.run
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.Slug
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.content.readContent
import com.yonatankarp.reroll.yaml.plugin.scanPlugins
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

private fun slug(text: String) = requireNotNull(Slug.parse(text))
private fun goto(scene: String) = StoryEffect.Goto(Scene.Id(slug(scene)))
private fun advance(clock: String) = StoryEffect.AdvanceClock(Clock.Id(slug(clock)), 1)
private fun effects(vararg effects: StoryEffect<GainLuck>) = Effects(effects.toList())

// What can be seen of a scene: each choice's label and what each of its branches does, or nothing for an ending.
private fun Adventure<GainLuck, *, *, *>.seen(scene: String): List<Pair<String, List<Effects<GainLuck>>>> =
    scene(Scene.Id(slug(scene))).choices.map { it.label to it.branches }

/** What the story tells and what it does next. */
private typealias Played = Pair<List<StoryEvent>, List<StoryFrame<*>>>

// The two adventures the d6 packs ship, read where they are: each loads with no issue, and holds what the story's
// own tests build of it by hand, as far as an adventure lets its parts be seen.
class ShippedAdventuresTest {
    private fun shipped(id: String): Adventure<GainLuck, HasLuck, D6Check, D6Encounter> {
        val catalog = scanPlugins(repository, listOf("tests/fixtures"))
        val selected = when (val selection = Selection.of(catalog.installed, PluginId.of(id), listOf(D6System.definition))) {
            is Selection.Selected -> selection
            is Selection.Refused -> error("Refused: ${selection.findings}")
        }
        return when (val content = readContent(repository, catalog, selected, D6Entries(), D6Story())) {
            is Content.Read -> content.adventures.getValue(PluginId.of(id))
            is Content.Refused -> error("Refused: ${content.issues}")
        }
    }

    @Test
    fun `the goblin ambush reads as its scenes say`() {
        // Given
        val expected = listOf(
            listOf(
                "Check the treeline" to listOf(
                    effects(StoryEffect.SetFlag(FlagId(slug("spotted-ambush")), true), goto("fight")),
                    effects(StoryEffect.StartEncounter(Encounter.Id("roadside")), goto("fight")),
                ),
                "Turn back and warn the village" to listOf(effects(goto("village"))),
            ),
            listOf("Drive them off" to listOf(effects(StoryEffect.System(GainLuck(1)), goto("safe-road")))),
            emptyList(),
            emptyList(),
        ) to listOf("d6-base:foe/goblin", "goblin-ambush:foe/chief").map { requireNotNull(ContentId.parse(it)) }

        // When
        val adventure = shipped("goblin-ambush")
        val actual = listOf("road", "fight", "village", "safe-road").map { adventure.seen(it) } to adventure.references

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house reads as its scenes say`() {
        // Given
        val expected = listOf(
            listOf(
                "Try the cellar door" to listOf(effects(advance("rising-dread"), goto("cellar-door"))),
                "Talk to the caretaker" to listOf(
                    effects(
                        StoryEffect.AdjustAttitude(Npc.Id(slug("caretaker")), 1),
                        StoryEffect.Reveal(Secret.Id(slug("buried-letter"))),
                        goto("cellar-door"),
                    ),
                ),
            ),
            listOf(
                "Force the lock" to listOf(
                    effects(goto("escape")),
                    effects(advance("rising-dread"), goto("escape")),
                    effects(goto("doors-seal")),
                ),
            ),
            listOf("Keep moving" to listOf(effects(goto("cellar-door")))),
            emptyList(),
            emptyList(),
        ) to listOf(requireNotNull(ContentId.parse("d6-base:foe/ghost"))) to -1

        // When
        val adventure = shipped("haunted-house")
        val scenes = listOf("hallway", "cellar-door", "footsteps-above", "doors-seal", "escape").map { adventure.seen(it) }
        val actual = scenes to adventure.references to adventure.begin().attitude(Npc.Id(slug("caretaker")))

        // Then
        assertEquals(expected, actual)
    }

    // The house's footsteps are a beat for when the dread has risen and the player has luck; its dread, once at 3,
    // seals the doors.
    @Test
    fun `the haunted house plays its beat and its clock as its files say`() {
        // Given
        val house = shipped("haunted-house")
        val hallway = house.begin().apply(StoryEvent.SceneEntered(Scene.Id(slug("hallway"))))
        val dread = Clock.Id(slug("rising-dread"))
        val dice = Rolls(0)
        val expected: Triple<Played, List<Int>, Played> = Triple(
            listOf(StoryEvent.BeatFired(Beat.Id(slug("footsteps")))) to
                listOf(StoryFrame.EnterScene(Scene.Id(slug("footsteps-above")))),
            listOf(1),
            listOf(StoryEvent.ClockAdvanced(dread, 3)) to listOf(StoryFrame.ApplyEffects(effects(goto("doors-seal")))),
        )

        // When
        val fired = house.run(StoryFrame.Director, hallway.apply(StoryEvent.ClockAdvanced(dread, 1)), Luck(1), dice)
        val advance = StoryFrame.ApplyEffects(effects(StoryEffect.AdvanceClock(dread, 3)))
        val sealed = house.run(advance, hallway, Luck(1), Rolls(0))
        val actual = Triple(fired.events to fired.frames, dice.asked, sealed.events to sealed.frames)

        // Then
        assertEquals(expected, actual)
    }
}
