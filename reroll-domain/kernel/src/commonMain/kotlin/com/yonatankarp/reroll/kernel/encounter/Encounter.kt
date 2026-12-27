package com.yonatankarp.reroll.kernel.encounter

import com.yonatankarp.reroll.kernel.content.ContentId

interface Encounter {
    val id: Id

    /** The content it names, in the order it names it: what must be there for it to be played. */
    val references: List<ContentId>

    /** An adventure's own name for one of its encounters. */
    @JvmInline
    value class Id(val value: String) {
        init {
            require(value.isNotBlank()) { "An encounter id can't be blank" }
        }

        override fun toString(): String = value
    }

    /** How an encounter ended for the party. */
    enum class Outcome { Victory, Defeat, Flee }

    /**
     * What the adventure has planned for the ways an encounter can end. [canFlee] offers the player a way out
     * mid-fight. With [standOffWins] that way out is only the story's own retreat, so a stand-off still ends as won
     * rather than sending the party back to choose the same fight again. With [defeatContinues], losing without the
     * player's character dying ends the encounter as a defeat the story carries on from.
     */
    data class Options(val canFlee: Boolean, val standOffWins: Boolean, val defeatContinues: Boolean) {
        init {
            require(canFlee || !standOffWins) { "A stand-off can only be won where there is a way out" }
        }
    }
}
