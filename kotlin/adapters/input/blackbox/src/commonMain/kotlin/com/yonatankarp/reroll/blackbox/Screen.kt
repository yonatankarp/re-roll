package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/**
 * What the player can observe of a run after a command: the [scene] the party is in as it reads, none before the
 * story comes to one; the text of each scene entered since the command before, in order, as each read then ([told]);
 * the [decision] waited on, who decides it ([actor]), its [prompt] and its [choices], in the order they are numbered;
 * and how the story [ended], none while it goes on.
 */
data class Screen(
    val scene: String?,
    val told: List<String>,
    val decision: String?,
    val actor: ActorId?,
    val prompt: String?,
    val choices: List<Option>,
    val ended: EndReason?,
)
