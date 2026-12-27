package com.yonatankarp.reroll.application.port.input.play

/** What came of taking back the last answer. */
sealed interface Undone {
    /**
     * The run stands at [session], as it stood before the answer taken back; what came of keeping it under its
     * autosave after, or none where the game keeps no autosave of it.
     */
    data class Back(val session: Session, val autosaved: Saved? = null) : Undone

    /** The answer stands, for [reason]. */
    data class Refused(val reason: Reason) : Undone

    /** Why an answer cannot be taken back, in the words the player is told. */
    enum class Reason(val said: String) {
        /** Only the run's start has been played. */
        NothingToUndo("There is no choice to undo."),

        /** The run's settings do not forgive a choice, and the answer was not a step that can be gone back over. */
        NotAllowed("This difficulty doesn't allow undoing a choice."),
    }
}
