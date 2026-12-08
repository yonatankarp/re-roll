package com.yonatankarp.reroll.application.port.input.shown

/** One line of what a run told since the last input: a scene entered, as it read then, or the rule system's words for what happened. */
data class Line(val kind: Kind, val text: String) {
    /** What a line tells of. */
    enum class Kind {
        /** A scene the story entered. */
        Scene,

        /** Something that happened under the rule system, in its words. */
        Event,
    }
}
