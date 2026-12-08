package com.yonatankarp.reroll.application.port.input.save

/** What came of deleting a save. */
sealed interface Deleted {
    /** Nothing is kept under the name any more, whether or not anything was. */
    data object Gone : Deleted

    /** The saves could not delete it, for what [said] says, and it is kept as it was. */
    data class NotDeleted(val said: String) : Deleted
}
