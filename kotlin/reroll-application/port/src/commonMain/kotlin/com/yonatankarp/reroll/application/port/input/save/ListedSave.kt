package com.yonatankarp.reroll.application.port.input.save

import com.yonatankarp.reroll.application.port.input.content.AdventureCard

/** A save as the list of saves gives it, by the [name] it is kept under. */
sealed interface ListedSave {
    val name: SaveName

    /**
     * A save of the [adventure] it names, by its card as the adventure's is now, or by its id alone when the
     * adventure is not there to play, with what it shows of itself ([card]), none when it was kept without one or its
     * card cannot be read; and whether it is a run's [earlierAutosave], the one a save taken up would have written
     * over, kept aside, which the player takes up only by choosing it; and whether it is the [current] one, the
     * autosave of the run being played.
     */
    data class Kept(
        override val name: SaveName,
        val adventure: AdventureCard,
        val card: SaveCard?,
        val earlierAutosave: Boolean = false,
        val current: Boolean = false,
    ) : ListedSave

    /** A save whose card cannot be read, nor its text, as the saves [said], which can only be deleted. */
    data class Damaged(override val name: SaveName, val said: String) : ListedSave
}
