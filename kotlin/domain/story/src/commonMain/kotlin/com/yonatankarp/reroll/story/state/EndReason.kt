package com.yonatankarp.reroll.story.state

/** Why an adventure is over. */
enum class EndReason {
    /** The story came to a scene that offers no choices. */
    Ending,

    /** The story came to a scene whose every choice is closed. */
    DeadEnd,

    Defeat,
}
