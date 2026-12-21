package com.yonatankarp.reroll.run.log

import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.story.state.StoryEvent

/** The clues the party found through what this entry's input brought about, in the order they were found. */
val LogEntry<*, *, *, *, *>.clues: List<StoryEvent.ClueRevealed>
    get() = events.mapNotNull { it.clue() }

/** The clue this found, if it found one. */
internal fun Happened<*, *, *, *, *>.clue(): StoryEvent.ClueRevealed? = when (this) {
    is Happened.OfStory -> when (event) {
        is StoryEvent.ClueRevealed -> event
        is StoryEvent.SceneEntered, is StoryEvent.FlagSet, is StoryEvent.ClockAdvanced, is StoryEvent.AttitudeAdjusted,
        is StoryEvent.ResourceAdjusted, is StoryEvent.SecretRevealed, is StoryEvent.BeatFired,
        is StoryEvent.CheckResolved, is StoryEvent.AdventureEnded, is StoryEvent.RestTaken,
        -> null
    }
    is Happened.OfRun, is Happened.OfSystem -> null
}
