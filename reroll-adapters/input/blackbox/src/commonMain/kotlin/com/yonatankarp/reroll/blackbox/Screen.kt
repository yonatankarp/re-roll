package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.application.port.input.shown.Line
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.story.state.EndReason

/**
 * What the player can observe of a run after a command: the [scene] the party is in as it reads, empty where it
 * has no text, none before the story comes to one; the text of each scene entered since the command before, in order, as each read then ([told]);
 * the [decision] waited on, who decides it ([actor]), its [prompt] and its [choices], in the order they are numbered;
 * and how the story [ended], none while it goes on. Then what the rule system draws around it: every line told since
 * the command before, scenes and the system's words alike ([log]); the small print of each choice that has some
 * ([details]); the player's sheet and the party's ([party]); whether the player's hero is dead ([playerDied]); the
 * choices that end the adventure while another carries it on ([endsEarly]); the title of the ending come to
 * ([ending]); the moment shown above the choices, such as treasure found ([card]); and the fight going on ([combat]).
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
    val card: Card?,
    val combat: Fight?,
) {
    /** A moment shown above the choices, as the contract keeps it: its [title], its [lines] and its closing [footer]. */
    data class Card(val title: String, val lines: List<String>, val footer: String?)

    /** A fight going on, as the contract keeps it: its [title], such as the round, and its [combatants] in turn order. */
    data class Fight(val title: String, val combatants: List<Combatant>)

    /**
     * One in a fight, as the turn order shows it: its [name], the [side] it fights on, whether it is the
     * one whose turn it is ([active]), the rule system's words for how it stands ([details]), and its [status] apart
     * from them, none while it stands.
     */
    data class Combatant(val name: String, val side: Combat.Side, val active: Boolean, val details: List<String>, val status: Status?)

    /** How one down in a fight stands, apart from its words. */
    enum class Status {
        /** Down with no hit points left, making death saves. */
        Dying,

        /** Down and stable. */
        Stable,

        /** Dead. */
        Dead,
    }
}
