package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.ImageBitmap
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.shown.ChoiceGroup

/**
 * What the game screen shows of a run of [adventure]: where the [run] stands, the scene's painting or else the
 * adventure's cover once read ([picture]), the last answer refused in the words the player is told ([refusal]), and
 * the choice that ends the adventure early while the player is asked whether to take it ([asking]).
 */
data class PlayScreen(
    val adventure: AdventureCard,
    val run: Run = Run.Opening,
    val picture: ImageBitmap? = null,
    val refusal: String? = null,
    val asking: ChoiceGroup.Choice? = null,
) {
    /** Where the run stands. */
    sealed interface Run {
        /** The run is being started. */
        data object Opening : Run

        /** The adventure cannot be played. */
        data object Refused : Run

        /** The run is under way, or has ended, at [page]. */
        data class Playing(val page: Page) : Run
    }
}
