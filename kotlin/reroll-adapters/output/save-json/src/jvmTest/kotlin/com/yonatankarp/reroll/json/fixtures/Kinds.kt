package com.yonatankarp.reroll.json.fixtures

import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.state.RunEvent
import com.yonatankarp.reroll.run.state.Stacked
import com.yonatankarp.reroll.story.frame.StoryFrame

/**
 * Every kind a value of [type] can be: [type] itself when it is not sealed, or else every kind of each type it permits,
 * so a kind added to a sealed type is among them without being listed.
 */
internal fun kindsOf(vararg types: Class<*>): Set<Class<*>> =
    types.flatMap { type -> if (type.isSealed) kindsOf(*type.permittedSubclasses) else setOf(type) }.toSet()

/** The kind of each input [save] logs. */
internal fun inputKindsIn(save: BoutSave): Set<Class<*>> = kindsAmong(save.log.map { it.input })

/** The kind of each thing [save] logs as happened, of what the run, the story or the system told in it, and of each told event. */
internal fun eventKindsIn(save: BoutSave): Set<Class<*>> {
    val happened = save.log.flatMap { it.events }
    val inner = happened.map { event ->
        when (event) {
            is Happened.OfRun -> event.event
            is Happened.OfStory -> event.event
            is Happened.OfSystem -> event.occurrence
        }
    }
    val told = happened.flatMap { event ->
        when (event) {
            is Happened.OfSystem -> when (val occurrence = event.occurrence) {
                is Occurrence.Told -> listOf(occurrence.event)
                is Occurrence.Own -> emptyList()
            }
            is Happened.OfRun, is Happened.OfStory -> emptyList()
        }
    }
    return kindsAmong(happened + inner + told)
}

/** The kind of each thing [save] stacks, at the start or pushed later, and of each step of the story among them. */
internal fun frameKindsIn(save: BoutSave): Set<Class<*>> {
    val stacked = stackedIn(save)
    return kindsAmong(stacked + storyFramesIn(stacked))
}

/** The kind of each effect the story's steps in [save] make. */
internal fun storyEffectKindsIn(save: BoutSave): Set<Class<*>> =
    kindsAmong(
        storyFramesIn(stackedIn(save)).flatMap { frame ->
            when (frame) {
                is StoryFrame.ApplyEffects -> frame.effects.all
                is StoryFrame.AfterEncounter -> frame.effects
                is StoryFrame.EnterScene, StoryFrame.Director, is StoryFrame.ResolveChoice -> emptyList()
            }
        },
    )

private fun stackedIn(save: BoutSave): List<Stacked<Exchange, Bell, Breathe>> = save.log.flatMap { it.events }.flatMap { event ->
    when (event) {
        is Happened.OfRun -> when (val run = event.event) {
            is RunEvent.RunStarted -> run.state.stack
            is RunEvent.FramePushed -> listOf(run.frame)
            is RunEvent.DiceRolled, RunEvent.FramePopped -> emptyList()
        }
        is Happened.OfStory, is Happened.OfSystem -> emptyList()
    }
}

private fun storyFramesIn(stacked: List<Stacked<Exchange, Bell, Breathe>>): List<StoryFrame<Breathe>> = stacked.flatMap { frame ->
    when (frame) {
        is Stacked.Story -> listOf(frame.frame)
        is Stacked.System, is Stacked.Waiting -> emptyList()
    }
}

private fun kindsAmong(values: List<Any>): Set<Class<*>> = values.map { it.javaClass }.toSet()
