package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.plot.Effects
import com.yonatankarp.reroll.story.plot.SceneId
import com.yonatankarp.reroll.story.plot.StoryEffect

/** A step of the story a run is waiting on. Running one changes nothing: it says what happened and what is next. */
sealed interface StoryFrame<out E : SystemEffect> {
    /** What is still to happen, the first of [effects] next. */
    class ApplyEffects<out E : SystemEffect>(effects: Effects<E>) : StoryFrame<E> {
        // A goto lands only after everything else has happened, and only the last one lands, so the party never
        // passes through a scene that something later overruled.
        val effects: Effects<E> = Effects(
            effects.all.filterNot { it is StoryEffect.Goto } +
                effects.all.filterIsInstance<StoryEffect.Goto>().takeLast(1),
        )
    }

    data class EnterScene(val scene: SceneId) : StoryFrame<Nothing>
}
