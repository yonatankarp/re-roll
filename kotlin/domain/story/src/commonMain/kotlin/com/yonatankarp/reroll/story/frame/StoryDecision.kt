package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Resume

/** What the scene a story stands in puts to the player: something to choose, or nothing, and so the story's end. */
sealed interface StoryDecision {
    /** Answered, [decision] gives the story's own frame for the choice made. */
    class Asked(val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>) : StoryDecision

    /** The scene has no choices. */
    data object Ending : StoryDecision

    /** The scene has choices, and every one of them is closed. */
    data object DeadEnd : StoryDecision
}
