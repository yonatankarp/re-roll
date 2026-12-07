package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/**
 * What the player can observe of a run after a command: the [scene] the party is in as it reads, none before the
 * story comes to one; the text of each scene entered since the command before, in order, as each read then ([told]);
 * the [decision] waited on, who decides it ([actor]), its [prompt] and its [choices], in the order they are numbered;
 * and how the story [ended], none while it goes on. Then what the rule system draws around it: every line told since
 * the command before, scenes and the system's words alike ([log]); the small print of each choice that has some
 * ([details]); the player's sheet and the party's ([party]); whether the player's hero is dead ([playerDied]); the
 * choices that end the adventure while another carries it on ([endsEarly]); and the title of the ending come to
 * ([ending]).
 */
data class Screen(
    val scene: String?,
    val told: List<String>,
    val decision: String?,
    val actor: ActorId?,
    val prompt: String?,
    val choices: List<Option>,
    val ended: EndReason?,
    val log: List<Line>,
    val details: Map<Option.Id, String>,
    val party: List<Sheet>,
    val playerDied: Boolean,
    val endsEarly: Set<Option.Id>,
    val ending: String?,
)
