package com.yonatankarp.reroll.kernel.system

import com.yonatankarp.reroll.kernel.decision.Option

/**
 * A rest a rule system lets the party take between a scene's choices, as the player reads it ([option], whose id is
 * the rest's own, a single word), with what it does in small print ([detail]), taken by the system's [effect].
 */
class RestOption<out E : SystemEffect>(val option: Option, val effect: E, val detail: String? = null) {
    init {
        require(option.id.value.none(Char::isWhitespace)) { "A rest's id is one word, not \"${option.id}\"" }
    }

    /** The rest as a scene offers it among its choices: its id after [PREFIX], as a player's input names it. */
    val offered: Option get() = Option(Option.Id("$PREFIX${option.id}"), option.label)

    companion object {
        /** What a rest's id follows among a scene's options, as in "rest:short". */
        const val PREFIX = "rest:"
    }
}
