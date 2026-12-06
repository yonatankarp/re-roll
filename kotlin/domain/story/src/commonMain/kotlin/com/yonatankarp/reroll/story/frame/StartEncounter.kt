package com.yonatankarp.reroll.story.frame

import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.system.SystemEffect
import com.yonatankarp.reroll.kernel.system.SystemPredicate
import com.yonatankarp.reroll.story.adventure.Adventure
import com.yonatankarp.reroll.story.scene.Rules
import com.yonatankarp.reroll.story.scene.StoryEffect
import com.yonatankarp.reroll.story.state.StoryState

/**
 * The rule system takes over for the encounter [id], told what the adventure has planned for its end. [rest] is
 * what the choice still had to do: where the story may have its own say once the encounter is over, that waits
 * for the outcome.
 */
internal fun <E : SystemEffect, P : SystemPredicate, N : Encounter> Adventure<E, P, *, N>.start(
    id: Encounter.Id,
    story: StoryState,
    rules: Rules<E, P, *, N>,
    rest: List<StoryEffect<E>>,
): StoryResult<E> {
    val planned = requireNotNull(encounter(id)) { "Unknown encounter $id" }
    val plansAnEnd = planned.onVictory != null || planned.onDefeat != null || planned.onFlee != null
    // The default retreat only when the scene still offers a choice: one whose every choice the fight's own choice
    // has closed (a "tried it" flag) would leave the party at a dead end.
    val canFlee = planned.onFlee != null ||
        story.scene?.let { here -> scene(here).choices.any { it.isOpen(story, rules) } } ?: false
    val options = Encounter.Options(
        canFlee = canFlee,
        standOffWins = canFlee && planned.onFlee == null,
        defeatContinues = planned.onDefeat != null,
    )
    val result = rules.start(planned.encounter, options)
    val after = if (plansAnEnd || canFlee) listOf(StoryFrame.AfterEncounter(id, rest)) else following(rest)
    return StoryResult(result.events, result.frames, after)
}
