package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.story.fixtures.LoadedDice
import com.yonatankarp.reroll.story.fixtures.Logged
import com.yonatankarp.reroll.story.fixtures.d6Rules
import com.yonatankarp.reroll.story.fixtures.effects
import com.yonatankarp.reroll.story.fixtures.manor
import com.yonatankarp.reroll.story.fixtures.manorStories
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent

// The manor's stories by name: "fresh" has begun and stands nowhere; "busy" stands in the hall, lit, with dread at 2,
// the crow at 5 and one flask of oil; "ended" is the busy one over. Dread stops at 5, the tide at 3, dusk at 1.

/** What comes of the first of [effects] where the manor's story named [story] stands, the rest left waiting. */
internal fun atTheManor(story: String, vararg effects: StoryEffect<GainLuck>): Came = came(
    manor().run(StoryFrame.ApplyEffects(effects(*effects)), manorStories().getValue(story), d6Rules(), LoadedDice()),
)

/** Every event of [effects] and of all they set off, in order, from the manor's story named [story]. */
internal fun playedAtTheManor(story: String, vararg effects: StoryEffect<GainLuck>): List<Logged> =
    manor().play(StoryFrame.ApplyEffects(effects(*effects)), manorStories().getValue(story), d6Rules(), LoadedDice())

/** What an effect of the story's own comes to: its events, and nothing left waiting. */
internal fun happened(vararg events: StoryEvent) = Came(null, events.toList(), emptyList())

/** What the rule system's own effect comes to: what the system says happened, and nothing of the story's. */
internal fun theSystemSaid(vararg events: Occurrence<LuckChanged>) =
    Came(Made(events.toList(), emptyList()), emptyList(), emptyList())

/** The same, with these effects waiting in one frame. */
internal infix fun Came.leaving(effects: List<StoryEffect<GainLuck>>) = copy(frames = listOf(frameOf(effects)))
