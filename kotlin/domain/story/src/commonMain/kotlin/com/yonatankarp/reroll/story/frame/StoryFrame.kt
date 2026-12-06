package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.frame.Frame
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.scene.Effects
import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.scene.StoryEffect

/** A step of the story a run is waiting on. Running one changes nothing: it says what happened and what is next. */
sealed interface StoryFrame<out E : SystemEffect> : Frame {
    /** What is still to happen, the first of [effects] next. */
    class ApplyEffects<out E : SystemEffect>(effects: Effects<E>) : StoryFrame<E> {
        // A goto lands only after everything else has happened, and only the last one lands, so the party never
        // passes through a scene that something later overruled.
        val effects: Effects<E> = Effects(
            effects.all.filterNot { it is StoryEffect.Goto } +
                effects.all.filterIsInstance<StoryEffect.Goto>().takeLast(1),
        )
    }

    data class EnterScene(val scene: Scene.Id) : StoryFrame<Nothing>

    /**
     * The player's [answer] to what [scene] offered: the choice's own id, or its place among the scene's choices.
     * Only the decision a scene offers makes one, so no answer reaches a choice that was not on offer.
     */
    @ConsistentCopyVisibility
    data class ResolveChoice internal constructor(val scene: Scene.Id, val answer: Option.Id) : StoryFrame<Nothing>
}
