package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.scene.destination

/** A step of the story a run is waiting on. Running one changes nothing: it says what happened and what is next. */
sealed interface StoryFrame<out E : SystemEffect> : Frame {
    /** What is still to happen, the first of [effects] next. Two that hold the same effects are equal. */
    @ConsistentCopyVisibility
    data class ApplyEffects<out E : SystemEffect> private constructor(val effects: Effects<E>) : StoryFrame<E> {
        companion object {
            // A goto lands only after everything else has happened, and only the last one lands, so the party never
            // passes through a scene that something later overruled.
            operator fun <E : SystemEffect> invoke(effects: Effects<E>): ApplyEffects<E> = ApplyEffects(
                Effects(
                    effects.all.filter { it.destination == null } +
                        effects.all.filter { it.destination != null }.takeLast(1),
                ),
            )
        }
    }

    data class EnterScene(val scene: Scene.Id) : StoryFrame<Nothing>

    /** The story's own turn after a scene is entered: it may cut to a beat. */
    data object Director : StoryFrame<Nothing>

    /**
     * Waits under the rule system's frames for [encounter] to end. [effects] is what the choice that started it
     * still had to do, in the order written: how the encounter ended decides whether any of it happens. Two that
     * wait for the same encounter with the same still to do are equal.
     */
    @ConsistentCopyVisibility
    data class AfterEncounter<out E : SystemEffect> private constructor(
        val encounter: Encounter.Id,
        val effects: List<StoryEffect<E>>,
    ) : StoryFrame<E> {
        companion object {
            /** The wait, with [effects] kept as they are now whatever becomes of the list given. */
            operator fun <E : SystemEffect> invoke(
                encounter: Encounter.Id,
                effects: List<StoryEffect<E>>,
            ): AfterEncounter<E> = AfterEncounter(encounter, effects.toList())
        }
    }

    /**
     * The player's [answer] to what [scene] offered: the choice's own id, or its place among the scene's choices when
     * it has none. A run makes one only from the decision a scene offers, so no answer it plays reaches a choice that
     * was not on offer; one read back from a save says what was answered then.
     */
    data class ResolveChoice(val scene: Scene.Id, val answer: Option.Id) : StoryFrame<Nothing>
}
