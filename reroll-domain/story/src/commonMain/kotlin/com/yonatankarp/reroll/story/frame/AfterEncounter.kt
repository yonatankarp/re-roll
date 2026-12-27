package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

/**
 * What the story does now that the encounter of [frame] is over. What the choice planned next assumes a win, so
 * only a win carries on with it, merged so that the outcome's goto replaces the choice's own.
 */
internal fun <E : SystemEffect> Adventure<E, *, *, *>.afterEncounter(
    frame: StoryFrame.AfterEncounter<E>,
    story: StoryState,
): StoryResult<E, Nothing> {
    val planned = encounter(frame.encounter)
    val effects: List<StoryEffect<E>> = when (story.lastEncounter) {
        Encounter.Outcome.Defeat -> planned?.onDefeat?.all.orEmpty()
        // Without a flight of the adventure's own, back into the scene the fight began in. An earlier scene could
        // lead on along paths that assume a win.
        Encounter.Outcome.Flee -> planned?.onFlee?.all ?: listOfNotNull(story.scene?.let { StoryEffect.Goto(it) })
        Encounter.Outcome.Victory, null -> frame.effects + planned?.onVictory?.all.orEmpty()
    }
    return StoryResult(frames = following(effects))
}
