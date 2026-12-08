package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.story.fixtures.GM_OPPORTUNITY
import com.yonatankarp.reroll.story.fixtures.Gate
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.Toll
import com.yonatankarp.reroll.story.fixtures.TollPaid
import com.yonatankarp.reroll.story.fixtures.TollRules
import com.yonatankarp.reroll.story.fixtures.WatchedRules
import com.yonatankarp.reroll.story.fixtures.Winch
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.entered
import com.yonatankarp.reroll.story.fixtures.gainLuck
import com.yonatankarp.reroll.story.fixtures.manor
import com.yonatankarp.reroll.story.fixtures.manorStories
import com.yonatankarp.reroll.story.fixtures.sceneId
import com.yonatankarp.reroll.story.fixtures.setFlag
import com.yonatankarp.reroll.story.fixtures.system
import com.yonatankarp.reroll.story.scene.Effects
import kotlin.test.Test
import kotlin.test.assertEquals

// A frame run at the manor: an entry, and what the story hands the rule system.
class RunFrameTest {
    // The director has its turn after every entry, whatever the scene, even one the adventure lacks.
    @Test
    fun `entering a scene says so and gives the director its turn`() {
        // Given
        val manor = manor()
        val stories = manorStories()
        val entries = listOf(
            "attic" to "fresh", "hall" to "fresh", "attic" to "busy", "hall" to "busy", "attic" to "ended",
            "hall" to "ended", "vault" to "fresh",
        )
        val expected =
            entries.map { (scene, _) -> Came(null, listOf(entered(scene)), listOf(StoryFrame.Director)) }

        // When
        val actual = entries.map { (scene, story) ->
            came(manor.run(StoryFrame.EnterScene(sceneId(scene)), stories.getValue(story), d6Rules(), LoadedDice()))
        }

        // Then
        assertEquals(expected, actual)
    }

    // The effect lists two events, has the gate raised, waits on a decision of its own and has the gate lowered. The
    // story hands that answer on as it came, events and what the system wants next each in the system's order, and
    // beside it only what was still to happen, in a frame of the story's own. Which of the two goes first is not the
    // story's to say and is not seen here.
    @Test
    fun `what the rule system makes of its own effect is handed on whole beside what was still to happen`() {
        // Given
        val manor = manor()
        val after = setFlag("after")
        val stories = listOf("fresh", "busy").map(manorStories()::getValue)
        val frames =
            listOf(effects(system(Toll(3))), effects(system(Toll(3)), after)).map { StoryFrame.ApplyEffects(it) }
        val paid = listOf(Occurrence.Own(TollPaid(3)), GM_OPPORTUNITY)
        val winch = Offered(
            "toll:winch", ActorId.PLAYER, "The gate sticks. Which way?", listOf("raise" to "Up", "lower" to "Down"),
        )
        val toll = Made(paid, listOf(Wanted.Run(Gate.Raise), Wanted.Waiting(winch, Winch), Wanted.Run(Gate.Lower)))
        val afterwards = listOf(frameOf(listOf(after)))
        val expected =
            List(2) { listOf(Came(toll, emptyList(), emptyList()), Came(toll, emptyList(), afterwards)) }

        // When
        val actual = stories.map { story -> frames.map { came(manor.run(it, story, TollRules, LoadedDice())) } }

        // Then
        assertEquals(expected, actual)
    }

    // Each frame of effects played until nothing waits: the system's effect alone, first, in the middle and last.
    // Wherever it stands the system is handed it once, and never the story's own effects around it.
    @Test
    fun `the rule system is handed its own effect once wherever it stands among the others`() {
        // Given
        val manor = manor()
        val story = manorStories().getValue("fresh")
        val first = setFlag("first")
        val second = setFlag("second")
        val standing = mapOf(
            "alone" to listOf(gainLuck(2)),
            "first" to listOf(gainLuck(3), first, second),
            "in the middle" to listOf(first, gainLuck(4), second),
            "last" to listOf(first, second, gainLuck(5)),
            "first and last" to listOf(gainLuck(1), first, gainLuck(6)),
        )
        val expected = mapOf(
            "alone" to listOf(GainLuck(2)),
            "first" to listOf(GainLuck(3)),
            "in the middle" to listOf(GainLuck(4)),
            "last" to listOf(GainLuck(5)),
            "first and last" to listOf(GainLuck(1), GainLuck(6)),
        )

        // When
        val actual = standing.mapValues { (_, effects) ->
            val rules = WatchedRules(d6Rules())
            manor.play(StoryFrame.ApplyEffects(Effects(effects)), story, rules, LoadedDice())
            rules.applied
        }

        // Then
        assertEquals(expected, actual)
    }
}
