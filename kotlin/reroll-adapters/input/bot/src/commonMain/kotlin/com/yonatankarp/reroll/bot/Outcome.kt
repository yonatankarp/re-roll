package com.yonatankarp.reroll.bot

import com.yonatankarp.reroll.story.scene.Scene
import com.yonatankarp.reroll.story.state.EndReason

/** What came of a run the bot played. */
sealed interface Outcome {
    /** Whether the run shows something wrong with the adventure or the rules. */
    val failed: Boolean

    /** The bot played the run until it stopped, in [scene], none before the story came to one, having [visited] those. */
    sealed interface Played : Outcome {
        val scene: Scene.Id?
        val visited: Set<Scene.Id>
    }

    /**
     * The story ended for [reason], an ending or a defeat of the party, both ways a run may end, and the run was played
     * again, which came out as [replay]. It failed when it did not come out the same.
     */
    data class Ended(
        val reason: EndReason,
        override val scene: Scene.Id?,
        override val visited: Set<Scene.Id>,
        val replay: Replay,
    ) : Played {
        init {
            require(reason != EndReason.DeadEnd) { "A run that came to a dead end is stuck, not ended" }
        }

        override val failed: Boolean get() = replay != Replay.Same

        /** What came of playing a run again from its seed and inputs. */
        sealed interface Replay {
            /** It came out the same, where it stood, got there the same way. */
            data object Same : Replay

            /** It came out otherwise. */
            data object Diverged : Replay

            /** An input could not be played again, for [said]. */
            data class Refused(val said: String) : Replay
        }
    }

    /** The story came to a scene whose every choice is closed. A failure; it is not played again. */
    data class DeadEnd(override val scene: Scene.Id?, override val visited: Set<Scene.Id>) : Played {
        override val failed: Boolean get() = true
    }

    /** A decision still waited when the bot had answered all it answers in a run. A failure; it is not played again. */
    data class TooLong(override val scene: Scene.Id?, override val visited: Set<Scene.Id>) : Played {
        override val failed: Boolean get() = true
    }

    /** An answer could not be played, for [said], so the run went no further. A failure. */
    data class Broke(val said: String) : Outcome {
        override val failed: Boolean get() = true
    }
}
