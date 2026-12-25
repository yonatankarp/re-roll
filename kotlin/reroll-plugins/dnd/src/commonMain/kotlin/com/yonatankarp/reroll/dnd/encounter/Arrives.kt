package com.yonatankarp.reroll.dnd.encounter

import com.yonatankarp.reroll.kernel.content.ContentId

/** When a monster an encounter keeps out of the fight's start comes into it. */
sealed interface Arrives {
    /** As the [round], 2 or later, begins. */
    data class Round(val round: Int) : Arrives {
        init {
            require(round >= 2) { "A monster arrives in round 2 or later, not $round" }
        }
    }

    /**
     * When the Initiative [count] comes up in the [round], 2 or later: after every creature that rolled the count or
     * higher, as ties go against it, and before any that rolled lower.
     */
    data class Count(val round: Int, val count: Int) : Arrives {
        init {
            require(round >= 2) { "A monster arrives in round 2 or later, not $round" }
        }
    }

    /** The moment any creature of [monster] in the fight is Bloodied, at half its Hit Points or fewer, down ones too. */
    data class Bloodied(val monster: ContentId) : Arrives
}
