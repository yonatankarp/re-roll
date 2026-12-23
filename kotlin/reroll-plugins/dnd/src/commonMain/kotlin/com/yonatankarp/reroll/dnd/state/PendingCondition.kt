package com.yonatankarp.reroll.dnd.state

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.monster.Monster
import com.yonatankarp.reroll.kernel.actor.ActorId

/**
 * A [condition] the story left on [actor] for the party's next fight, given by a creature of the stat block [of] when
 * it has a source, and lasting that whole fight, or [rounds] of it when written, with the [repeats] save it is shaken
 * off with, if any.
 */
data class PendingCondition(
    val actor: ActorId,
    val condition: Condition,
    val of: Monster.Id? = null,
    val rounds: Int? = null,
    val repeats: ActiveEffect.RepeatedSave? = null,
) {
    init {
        require((of != null) == condition.sourced) { "Only a fear or a charm, and each of them, has a source: $condition of $of" }
        require(rounds == null || rounds >= 1) { "A condition lasts a round or more, not $rounds" }
    }
}
