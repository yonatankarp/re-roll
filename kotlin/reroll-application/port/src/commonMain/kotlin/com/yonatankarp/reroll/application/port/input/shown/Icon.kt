package com.yonatankarp.reroll.application.port.input.shown

/** A small picture a rule system puts beside what it shows, such as a line of the journal or a thing carried. */
enum class Icon {
    /** An attack that struck. */
    Hit,

    /** An attack that missed. */
    Miss,

    /** A spell cast. */
    Spell,

    /** A roll that reached what it had to. */
    Success,

    /** A roll that fell short. */
    Failure,
}
