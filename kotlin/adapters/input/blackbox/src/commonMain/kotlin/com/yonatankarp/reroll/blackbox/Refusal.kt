package com.yonatankarp.reroll.blackbox

/** Why the game would not take a command. */
enum class Refusal {
    /** No choice on screen is the one named, as there is none once the story has ended. */
    NotAChoice,

    /** The label names more than one choice. */
    Ambiguous,

    /** Nothing is saved under the name. */
    NoSuchSave,
}
