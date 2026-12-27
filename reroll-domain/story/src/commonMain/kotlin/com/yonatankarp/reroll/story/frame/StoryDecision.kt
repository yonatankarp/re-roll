package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.story.scene.Scene

/** What the scene a story stands in puts to the player: something to choose, or nothing, and so the story's end. */
sealed interface StoryDecision {
    /**
     * Answered, [decision] gives the story's own frame for the choice made. Of its options, [rests] are the rule
     * system's rests and [actions] what the system lets the player do between the scene's choices; the rest are the
     * scene's own choices. The same story asked again offers an equal decision.
     */
    class Asked(
        val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>,
        rests: Set<Option.Id> = emptySet(),
        actions: Set<Option.Id> = emptySet(),
    ) : StoryDecision {
        val rests: Set<Option.Id> = rests.toSet()
        val actions: Set<Option.Id> = actions.toSet()

        /**
         * The choices [scene] has on [options]. Whoever holds the decision can reach its resume, so the resume itself
         * keeps to what was on offer.
         */
        internal data class OnOffer(val scene: Scene.Id, val options: List<Option.Id>) :
            Resume<StoryFrame.ResolveChoice> {
            override fun answered(answer: Option.Id): StoryFrame.ResolveChoice {
                if (answer !in options) throw Refusal("Scene $scene does not offer \"$answer\"")
                return StoryFrame.ResolveChoice(scene, answer)
            }
        }
    }

    /** The scene has no choices. */
    data object Ending : StoryDecision

    /** The scene has choices, and every one of them is closed. */
    data object DeadEnd : StoryDecision
}
