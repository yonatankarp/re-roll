package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup

/**
 * What the game screen shows of a run of [adventure]: where the [run] stands, the scene's painting or else the
 * adventure's cover once read ([picture]), the last answer refused in the words the player is told ([refusal]), what
 * is [open] over the page, if anything, whether the run as it stands is [kept] in a save, and what came of the
 * player's last save, until the next answer, or of the last autosave that failed, until a save is kept ([note]).
 */
data class PlayScreen(
    val adventure: AdventureCard,
    val run: Run = Run.Opening,
    val picture: ImageBitmap? = null,
    val refusal: String? = null,
    val open: Open? = null,
    val kept: Boolean = false,
    val note: Note? = null,
) {
    /** The page shown, once the run is under way or has ended. */
    val page: Page?
        get() = when (run) {
            Run.Opening, Run.Refused, is Run.Unloaded -> null
            is Run.Playing -> run.page
        }

    /** Whether the story goes on: a page is shown and it has not ended. */
    val underWay: Boolean get() = page?.let { it.closing == null } == true

    /** Where the run stands. */
    sealed interface Run {
        /** The run is being started. */
        data object Opening : Run

        /** The adventure cannot be played. */
        data object Refused : Run

        /** The save cannot be taken up again, for what [why] tells the player. */
        data class Unloaded(val why: String) : Run

        /** The run is under way, or has ended, at [page]. */
        data class Playing(val page: Page) : Run
    }

    /** What is open over the page, which takes no choice while it is. */
    sealed interface Open {
        /** The party's sheets, in their drawer. */
        data object Party : Open

        /** The question whether to leave the adventure for the menu. */
        data object Leaving : Open

        /** The question whether to start the adventure again from its beginning. */
        data object Restarting : Open

        /** The question whether to take [choice], which ends the adventure while another choice carries it on. */
        data class EndingEarly(val choice: ChoiceGroup.Choice) : Open
    }

    /** What came of the player's last save, or of an autosave that failed. */
    sealed interface Note {
        /** The run is saved. */
        data object Saved : Note

        /** The run could not be saved, for what [why] tells the player. */
        data class NotSaved(val why: String) : Note

        /** The run could not be kept after the last answer, for what [why] tells the player. */
        data class AutosaveFailed(val why: String) : Note
    }
}
