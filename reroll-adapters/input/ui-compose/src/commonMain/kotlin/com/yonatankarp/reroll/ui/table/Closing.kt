package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.story.state.EndReason

/**
 * The words for how an adventure ended: a [title], a line under it ([text]) where the title alone says too little,
 * what the run's moments added up to ([tally]), such as "4 foes defeated · 1 level gained", where it counted any, and
 * whether it ended in the hero's own death ([fallen]).
 */
data class Closing(val title: String, val text: String?, val tally: String? = null, val fallen: Boolean = false) {
    companion object {
        /**
         * The words for a story that [ended] so: an ending by its title, [ending], since its scene has just been read;
         * a dead end; or a defeat, the hero's death if the [playerDied], else the party's fall; each with the [tally]
         * of the run's moments, in the rule system's words, one after another, however the story ended.
         */
        fun of(ended: EndReason, ending: String?, playerDied: Boolean, tally: List<String> = emptyList()): Closing {
            val counted = tally.takeIf { it.isNotEmpty() }?.joinToString(TALLY_BETWEEN)
            return when (ended) {
                EndReason.Ending -> Closing(ending ?: "The end", null, counted)
                EndReason.DeadEnd -> Closing("A dead end", "The story has no choices left to offer you.", counted)
                EndReason.Defeat ->
                    if (playerDied) Closing("You have died", "Your story ends here, whatever became of your companions.", counted, fallen = true)
                    else Closing("Your party has fallen", "Nobody is left standing to carry on.", counted)
            }
        }
    }
}

/** What stands between the counts of an ending's tally. */
private const val TALLY_BETWEEN = " · "
