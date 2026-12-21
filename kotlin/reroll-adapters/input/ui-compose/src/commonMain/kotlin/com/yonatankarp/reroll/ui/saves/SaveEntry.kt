package com.yonatankarp.reroll.ui.saves

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.SaveName

/** A save as the saves screen shows it, by the [name] it is kept under. */
sealed interface SaveEntry {
    val name: SaveName

    /** What the card is read out as, and what a question about it names. */
    val label: String

    /** The adventure it is shelved under among the saves: its title, or its id where the save cannot say. */
    val shelf: String

    /**
     * A save that can be loaded, of the [adventure] it names: who it shows first ([heading]), the adventure's title
     * under it when the heading is the hero's ([adventureTitle]), the [scene] it was kept in, who kept it and when
     * ([kept], such as "Autosave · 2 min. ago"), the date it was kept, in full ([date]), the scene's painting
     * ([picture]), and whether it is the [current] one, the autosave of the run being played; whatever the save does
     * not show is none.
     */
    data class Loadable(
        override val name: SaveName,
        val adventure: AdventureCard,
        val heading: String,
        val adventureTitle: String?,
        val scene: String?,
        val kept: String,
        val date: String?,
        val picture: PicturePath?,
        val current: Boolean = false,
    ) : SaveEntry {
        override val label: String get() = listOfNotNull(heading, adventureTitle, kept, CURRENT.takeIf { current }).joinToString(", ")

        override val shelf: String get() = adventure.title
    }

    /** A save whose card cannot be read, for what the saves said ([why]), which can only be thrown away, as [label] names it. */
    data class Damaged(override val name: SaveName, override val label: String, val why: String) : SaveEntry {
        override val shelf: String get() = name.adventure.value
    }
}

/** The mark on the autosave of the run being played. */
internal const val CURRENT = "Current"
