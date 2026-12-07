package com.yonatankarp.reroll.ui.table

import com.yonatankarp.reroll.story.state.EndReason

/** The words for how an adventure ended: a [title], and a line under it ([text]) where the title alone says too little. */
data class Closing(val title: String, val text: String?) {
    companion object {
        /**
         * The words for a story that [ended] so: an ending by its title, [ending], since its scene has just been read;
         * a dead end; or a defeat, the hero's death if the [playerDied], else the party's fall.
         */
        fun of(ended: EndReason, ending: String?, playerDied: Boolean): Closing = when (ended) {
            EndReason.Ending -> Closing(ending ?: "The end", null)
            EndReason.DeadEnd -> Closing("A dead end", "The story has no choices left to offer you.")
            EndReason.Defeat ->
                if (playerDied) Closing("You have died", "Your story ends here, whatever became of your companions.")
                else Closing("Your party has fallen", "Nobody is left standing to carry on.")
        }
    }
}
