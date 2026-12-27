package com.yonatankarp.reroll.application.port.input.shown

/**
 * One line of what a run told since the last input: a scene entered, as it read then, or the rule system's words for
 * what happened; the picture an event's line wears, when it has one ([icon]); and the round of the fight it happened
 * in, none outside a fight ([round]).
 */
data class Line(val kind: Kind, val text: String, val icon: Icon? = null, val round: Int? = null) {
    init {
        require(round == null || round >= 1) { "A fight's rounds count from 1, not $round" }
    }

    /** What a line tells of. */
    enum class Kind {
        /** A scene the story entered. */
        Scene,

        /** Something that happened under the rule system, in its words. */
        Event,
    }
}
