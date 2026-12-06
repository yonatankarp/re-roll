package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.story.scene.Scene

/** What the scene a story stands in puts to the player: something to choose, or nothing, and so the story's end. */
sealed interface StoryDecision {
    /**
     * Answered, [decision] gives the story's own frame for the choice made. The same story asked again offers an
     * equal decision.
     */
    class Asked(val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>) : StoryDecision {
        /**
         * The choices [scene] has on [options]. Whoever holds the decision can reach its resume, so the resume itself
         * keeps to what was on offer.
         */
        internal data class OnOffer(val scene: Scene.Id, val options: List<Option.Id>) :
            Resume<StoryFrame.ResolveChoice> {
            override fun answered(answer: Option.Id): StoryFrame.ResolveChoice {
                require(answer in options) { "Scene $scene does not offer \"$answer\"" }
                return StoryFrame.ResolveChoice(scene, answer)
            }
        }
    }

    /** The scene has no choices. */
    data object Ending : StoryDecision

    /** The scene has choices, and every one of them is closed. */
    data object DeadEnd : StoryDecision
}
