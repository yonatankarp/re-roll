package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.decision.Decision

/** What the scene a story stands in puts to the player: something to choose, or nothing, and so the story's end. */
sealed interface StoryDecision {
    class Asked(val decision: Decision) : StoryDecision

    /** The scene has no choices. */
    data object Ending : StoryDecision

    /** The scene has choices, and every one of them is closed. */
    data object DeadEnd : StoryDecision
}
