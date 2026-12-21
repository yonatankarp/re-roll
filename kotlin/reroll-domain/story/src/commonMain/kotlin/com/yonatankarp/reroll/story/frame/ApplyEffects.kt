package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Clock
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.Secret
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryEvent
import com.yonatankarp.reroll.story.state.StoryState

/**
 * The first effect of [frame] happens. The rest wait in a frame of their own, so each effect finds the story as
 * the ones before it left it.
 */
internal fun <E : SystemEffect, P : SystemPredicate, N : Encounter, X : Any> Adventure<E, P, *, N>.applyFirst(
    frame: StoryFrame.ApplyEffects<E>,
    story: StoryState,
    rules: Rules<E, P, *, N, X>,
): StoryResult<E, X> {
    val rest = frame.effects.all.drop(1)
    return when (val effect = frame.effects.all.first()) {
        is StoryEffect.SetFlag -> happened(rest, StoryEvent.FlagSet(effect.flag, effect.value))
        // A frame keeps its goto last, so nothing is left to follow it.
        is StoryEffect.Goto -> StoryResult(frames = listOf(StoryFrame.EnterScene(effect.scene)))
        is StoryEffect.AdvanceClock -> advance(clock(effect.clock), effect.by, story, rest)
        is StoryEffect.AdjustAttitude -> happened(rest, adjusted(effect, story))
        is StoryEffect.AdjustResource -> happened(rest, adjusted(effect, story))
        is StoryEffect.StartEncounter -> start(effect.encounter, story, rules, rest)
        is StoryEffect.Reveal -> reveal(secret(effect.secret), story, rest)
        is StoryEffect.System -> StoryResult(rules.apply(effect.effect), frames = following(rest))
    }
}

private fun <E : SystemEffect> happened(
    rest: List<StoryEffect<E>>,
    vararg events: StoryEvent,
): StoryResult<E, Nothing> = StoryResult(events = events.toList(), frames = following(rest))

/** The frame in which [effects] wait their turn, or none when nothing is left to happen. */
internal fun <E : SystemEffect> following(effects: List<StoryEffect<E>>): List<StoryFrame<E>> =
    if (effects.isEmpty()) emptyList() else listOf(StoryFrame.ApplyEffects(Effects(effects)))

private fun <E : SystemEffect> advance(
    clock: Clock<E>,
    by: Int,
    story: StoryState,
    rest: List<StoryEffect<E>>,
): StoryResult<E, Nothing> {
    val before = story.clock(clock.id)
    val after = clock.advanced(before, by)
    // What the thresholds set off joins what was still to happen in one frame, so a threshold's goto replaces the
    // one already waiting there.
    return happened(rest + clock.crossed(before, after), StoryEvent.ClockAdvanced(clock.id, after))
}

private fun adjusted(effect: StoryEffect.AdjustAttitude, story: StoryState) =
    StoryEvent.AttitudeAdjusted(effect.npc, story.attitude(effect.npc) + effect.by)

// A party can't owe, so an adventure that charges a price asks first whether the party has it.
private fun adjusted(effect: StoryEffect.AdjustResource, story: StoryState) =
    StoryEvent.ResourceAdjusted(effect.resource, maxOf(0, story.resource(effect.resource) + effect.by))

private fun <E : SystemEffect> reveal(secret: Secret, story: StoryState, rest: List<StoryEffect<E>>) = happened(
    rest,
    StoryEvent.SecretRevealed(secret.id),
    StoryEvent.ClueRevealed(secret.id, secret.clueIn(story.scene).text),
)
