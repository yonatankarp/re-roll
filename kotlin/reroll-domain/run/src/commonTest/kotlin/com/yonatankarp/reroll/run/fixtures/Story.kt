package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.StoryFrame
import com.yonatankarp.reroll.story.scene.Beat
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.FlagId
import com.yonatankarp.reroll.story.scene.Npc
import com.yonatankarp.reroll.story.scene.ResourceId
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.EndReason
import com.yonatankarp.reroll.story.state.StoryEvent

// What an adventure of the run's tests says happens, what a story waits on, and what happens to a story, each by the
// slugs the adventure writes.

internal fun setFlag(flag: String, value: Boolean = true) = StoryEffect.SetFlag(FlagId(slug(flag)), value)

internal fun goto(scene: String) = StoryEffect.Goto(sceneId(scene))

internal fun adjust(resource: String, by: Int) = StoryEffect.AdjustResource(ResourceId(slug(resource)), by)

internal fun advance(clock: String, by: Int) = StoryEffect.AdvanceClock(Clock.Id(slug(clock)), by)

internal fun adjustAttitude(npc: String, by: Int) = StoryEffect.AdjustAttitude(Npc.Id(slug(npc)), by)

internal fun reveal(secret: String) = StoryEffect.Reveal(Secret.Id(slug(secret)))

internal fun startEncounter(encounter: String) = StoryEffect.StartEncounter(Encounter.Id(encounter))

internal fun gainLuck(amount: Int) = StoryEffect.System(GainLuck(amount))

internal fun <E : SystemEffect> effects(vararg effects: StoryEffect<E>) = Effects(effects.toList())

/** What a run waits on to do [effects], the first of them next. */
internal fun <E : SystemEffect> toDo(vararg effects: StoryEffect<E>) =
    Stacked.Story(StoryFrame.ApplyEffects(Effects(effects.toList())))

/** What a run waits on for [encounter] to end, with [effects] still to do. */
internal fun <E : SystemEffect> afterEncounter(encounter: String, vararg effects: StoryEffect<E>) =
    Stacked.Story(StoryFrame.AfterEncounter(Encounter.Id(encounter), effects.toList()))

/** The story's own turn, waiting on a run's stack. */
internal val DIRECTOR = Stacked.Story(StoryFrame.Director)

internal fun flagSet(flag: String, value: Boolean = true) = StoryEvent.FlagSet(FlagId(slug(flag)), value)

internal fun clockAdvanced(clock: String, value: Int) = StoryEvent.ClockAdvanced(Clock.Id(slug(clock)), value)

internal fun attitudeAdjusted(npc: String, value: Int) = StoryEvent.AttitudeAdjusted(Npc.Id(slug(npc)), value)

internal fun resourceAdjusted(resource: String, value: Int) =
    StoryEvent.ResourceAdjusted(ResourceId(slug(resource)), value)

internal fun secretRevealed(secret: String) = StoryEvent.SecretRevealed(Secret.Id(slug(secret)))

internal fun clueRevealed(secret: String, text: String) = StoryEvent.ClueRevealed(Secret.Id(slug(secret)), text)

internal fun beatFired(beat: String) = StoryEvent.BeatFired(Beat.Id(slug(beat)))

internal fun checkResolved(outcome: String) = StoryEvent.CheckResolved(Outcomes.Key(outcome))

internal fun adventureEnded(reason: EndReason) = StoryEvent.AdventureEnded(reason)
